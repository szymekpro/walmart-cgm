package com.szymek.cgm.core.sync;

import com.szymek.cgm.core.TestcontainersConfiguration;
import com.szymek.cgm.core.dexcom.DexcomGlucoseValue;
import com.szymek.cgm.core.dexcom.DexcomShareClient;
import com.szymek.cgm.core.reading.GlucoseReadingRepository;
import com.szymek.cgm.core.reading.TrendDirection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.szymek.cgm.core.reading.GlucoseReading;
import com.szymek.cgm.core.reading.ReadingSource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.BDDMockito.given;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class GlucoseSyncServiceTests {

    @MockitoBean
    DexcomShareClient client;

    @Autowired
    GlucoseSyncService syncService;

    @Autowired
    GlucoseReadingRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void storesOnlyNewReadings() {
        given(client.latestReadings(anyInt(), anyInt())).willReturn(List.of(
                new DexcomGlucoseValue("Date(1765731600000)", null, 112, "Flat"),
                new DexcomGlucoseValue("Date(1765731900000)", null, 118, "FortyFiveUp")));

        assertThat(syncService.sync()).isEqualTo(2);
        assertThat(syncService.sync()).isZero();

        given(client.latestReadings(anyInt(), anyInt())).willReturn(List.of(
                new DexcomGlucoseValue("Date(1765731900000)", null, 118, "FortyFiveUp"),
                new DexcomGlucoseValue("Date(1765732200000)", null, 125, "SingleUp")));

        assertThat(syncService.sync()).isEqualTo(1);
        assertThat(repository.findAll()).hasSize(3)
                .anySatisfy(r -> assertThat(r.getTrend()).isEqualTo(TrendDirection.SINGLE_UP));
    }

    @Test
    void fetchesFullDayWhenDatabaseIsEmpty() {
        given(client.latestReadings(anyInt(), anyInt())).willReturn(List.of());

        syncService.sync();

        verify(client).latestReadings(1440, 289);
    }

    @Test
    void fetchesOnlyGapSinceLastReadingPlusMargin() {
        Instant now = Instant.now();
        repository.save(new GlucoseReading(now.minus(2, ChronoUnit.HOURS), 100, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));
        given(client.latestReadings(anyInt(), anyInt())).willReturn(List.of());

        syncService.sync();

        // 120 min gap + 10 min margin, maxCount = 130 / 5 + 1
        verify(client).latestReadings(eq(130), eq(27));
    }

    @Test
    void windowIsCappedAt24Hours() {
        Instant now = Instant.now();
        assertThat(GlucoseSyncService.windowMinutes(null, now)).isEqualTo(1440);
        assertThat(GlucoseSyncService.windowMinutes(now.minus(3, ChronoUnit.DAYS), now)).isEqualTo(1440);
        assertThat(GlucoseSyncService.windowMinutes(now.minus(12, ChronoUnit.HOURS), now)).isEqualTo(730);
        assertThat(GlucoseSyncService.windowMinutes(now, now)).isEqualTo(10);
    }
}
