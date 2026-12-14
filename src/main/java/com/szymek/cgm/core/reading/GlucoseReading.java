package com.szymek.cgm.core.reading;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "cgm_glucose_reading")
public class GlucoseReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reading_ts", nullable = false)
    private Instant readingTime;

    @Column(name = "value_mg_dl", nullable = false)
    private int valueMgDl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TrendDirection trend;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReadingSource source;

    @Column(name = "created_ts", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    public GlucoseReading(Instant readingTime, int valueMgDl, TrendDirection trend, ReadingSource source) {
        this.readingTime = readingTime;
        this.valueMgDl = valueMgDl;
        this.trend = trend;
        this.source = source;
    }

    /** Value in mmol/L (mg/dL / 18.0), rounded to one decimal place. */
    public double getValueMmolL() {
        return Math.round(valueMgDl / 18.0 * 10) / 10.0;
    }
}
