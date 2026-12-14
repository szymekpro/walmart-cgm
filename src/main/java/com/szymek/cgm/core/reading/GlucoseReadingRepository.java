package com.szymek.cgm.core.reading;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface GlucoseReadingRepository extends JpaRepository<GlucoseReading, Long> {

    boolean existsByReadingTimeAndSource(Instant readingTime, ReadingSource source);

    List<GlucoseReading> findByReadingTimeAfterOrderByReadingTimeDesc(Instant from);

    Optional<GlucoseReading> findTopBySourceOrderByReadingTimeDesc(ReadingSource source);
}
