package com.szymek.cgm.core.reading;

import com.szymek.cgm.core.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class GlucoseReadingRepositoryTests {

    @Autowired
    GlucoseReadingRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void savesAndReadsRecentReadingsNewestFirst() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        repository.save(new GlucoseReading(now.minus(10, ChronoUnit.MINUTES), 110, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));
        repository.save(new GlucoseReading(now.minus(5, ChronoUnit.MINUTES), 118, TrendDirection.FORTY_FIVE_UP, ReadingSource.DEXCOM_SHARE));
        repository.save(new GlucoseReading(now.minus(2, ChronoUnit.DAYS), 90, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));

        var recent = repository.findByReadingTimeAfterOrderByReadingTimeDesc(now.minus(1, ChronoUnit.HOURS));

        assertThat(recent).extracting(GlucoseReading::getValueMgDl).containsExactly(118, 110);
        assertThat(recent.getFirst().getValueMmolL()).isEqualTo(6.6);
        assertThat(repository.existsByReadingTimeAndSource(now.minus(5, ChronoUnit.MINUTES), ReadingSource.DEXCOM_SHARE)).isTrue();
    }

    @Test
    void rejectsDuplicateReadingTime() {
        Instant t = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        repository.saveAndFlush(new GlucoseReading(t, 100, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));

        assertThatThrownBy(() -> repository.saveAndFlush(new GlucoseReading(t, 101, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void mapsDexcomTrendNames() {
        assertThat(TrendDirection.fromDexcom("FortyFiveUp")).isEqualTo(TrendDirection.FORTY_FIVE_UP);
        assertThat(TrendDirection.fromDexcom("DoubleDown")).isEqualTo(TrendDirection.DOUBLE_DOWN);
        assertThat(TrendDirection.fromDexcom("RateOutOfRange")).isEqualTo(TrendDirection.RATE_OUT_OF_RANGE);
        assertThat(TrendDirection.fromDexcom("Whatever")).isEqualTo(TrendDirection.NONE);
    }
}
