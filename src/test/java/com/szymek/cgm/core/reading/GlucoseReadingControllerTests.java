package com.szymek.cgm.core.reading;

import com.szymek.cgm.core.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class GlucoseReadingControllerTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    GlucoseReadingRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void returnsReadingsFromRequestedWindowNewestFirst() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        repository.save(new GlucoseReading(now.minus(30, ChronoUnit.MINUTES), 100, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));
        repository.save(new GlucoseReading(now.minus(5, ChronoUnit.MINUTES), 126, TrendDirection.SINGLE_UP, ReadingSource.DEXCOM_SHARE));
        repository.save(new GlucoseReading(now.minus(3, ChronoUnit.HOURS), 90, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));

        assertThat(mvc.get().uri("/api/readings?hours=1"))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.length()", v -> assertThat(v).isEqualTo(2))
                .hasPathSatisfying("$[0].valueMgDl", v -> assertThat(v).isEqualTo(126))
                .hasPathSatisfying("$[0].valueMmolL", v -> assertThat(v).isEqualTo(7.0))
                .hasPathSatisfying("$[0].trend", v -> assertThat(v).isEqualTo("SINGLE_UP"));

        assertThat(mvc.get().uri("/api/readings")).bodyJson()
                .hasPathSatisfying("$.length()", v -> assertThat(v).isEqualTo(3));
    }

    @Test
    void latestReturnsNewestOr404() {
        assertThat(mvc.get().uri("/api/readings/latest")).hasStatus(404);

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        repository.save(new GlucoseReading(now.minus(10, ChronoUnit.MINUTES), 100, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));
        repository.save(new GlucoseReading(now.minus(5, ChronoUnit.MINUTES), 104, TrendDirection.FLAT, ReadingSource.DEXCOM_SHARE));

        assertThat(mvc.get().uri("/api/readings/latest"))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.valueMgDl", v -> assertThat(v).isEqualTo(104));
    }
}
