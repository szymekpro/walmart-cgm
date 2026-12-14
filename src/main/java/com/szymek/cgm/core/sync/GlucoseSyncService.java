package com.szymek.cgm.core.sync;

import com.szymek.cgm.core.dexcom.DexcomGlucoseValue;
import com.szymek.cgm.core.dexcom.DexcomShareClient;
import com.szymek.cgm.core.reading.GlucoseReading;
import com.szymek.cgm.core.reading.GlucoseReadingRepository;
import com.szymek.cgm.core.reading.ReadingSource;
import com.szymek.cgm.core.reading.TrendDirection;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Incremental sync from Dexcom Share.
 * <p>
 * The fetch window is computed from the newest reading in the DB: {@code now - lastReading + margin},
 * capped at the Share limit of 24 h (also used when the DB is empty). The unique key on
 * (reading_ts, source) plus the exists-check keep it idempotent, so overlapping windows are harmless.
 * If the gap is longer than 24 h, the readings in between are no longer available from Share.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GlucoseSyncService {

    /** Extra minutes fetched on top of the gap, so readings that arrive late are not missed. */
    static final int MARGIN_MINUTES = 10;
    /** Dexcom G6/G7 produce one reading every 5 minutes. */
    static final int READING_INTERVAL_MINUTES = 5;

    private final DexcomShareClient client;
    private final GlucoseReadingRepository repository;

    /** @return number of newly stored readings */
    @Transactional
    public int sync() {
        Instant now = Instant.now();
        Optional<Instant> last = repository.findTopBySourceOrderByReadingTimeDesc(ReadingSource.DEXCOM_SHARE)
                .map(GlucoseReading::getReadingTime);
        int minutes = windowMinutes(last.orElse(null), now);
        int maxCount = minutes / READING_INTERVAL_MINUTES + 1;

        if (last.isPresent() && Duration.between(last.get(), now).toMinutes() > DexcomShareClient.MAX_MINUTES) {
            log.warn("Last stored reading is from {} (more than 24 h ago); readings older than 24 h cannot be fetched from Dexcom Share", last.get());
        }

        List<DexcomGlucoseValue> values = client.latestReadings(minutes, maxCount);
        int saved = 0;
        for (DexcomGlucoseValue value : values) {
            Instant ts = value.timestamp();
            if (repository.existsByReadingTimeAndSource(ts, ReadingSource.DEXCOM_SHARE)) {
                continue;
            }
            repository.save(new GlucoseReading(ts, value.value(), TrendDirection.fromDexcom(value.trend()), ReadingSource.DEXCOM_SHARE));
            saved++;
        }
        log.info("Dexcom sync: window {} min, {} readings received, {} new", minutes, values.size(), saved);
        return saved;
    }

    /** Minutes to fetch: gap since the last reading + margin, between 1 and 1440 (1440 when there is no reading yet). */
    static int windowMinutes(Instant lastReading, Instant now) {
        if (lastReading == null) {
            return DexcomShareClient.MAX_MINUTES;
        }
        long gap = Duration.between(lastReading, now).toMinutes() + MARGIN_MINUTES;
        return (int) Math.clamp(gap, 1, DexcomShareClient.MAX_MINUTES);
    }
}
