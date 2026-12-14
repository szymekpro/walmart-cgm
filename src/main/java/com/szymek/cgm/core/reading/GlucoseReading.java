package com.szymek.cgm.core.reading;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "glucose_reading")
public class GlucoseReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reading_time", nullable = false)
    private Instant readingTime;

    @Column(name = "value_mg_dl", nullable = false)
    private int valueMgDl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TrendDirection trend;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReadingSource source;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected GlucoseReading() {
    }

    public GlucoseReading(Instant readingTime, int valueMgDl, TrendDirection trend, ReadingSource source) {
        this.readingTime = readingTime;
        this.valueMgDl = valueMgDl;
        this.trend = trend;
        this.source = source;
    }

    public Long getId() {
        return id;
    }

    public Instant getReadingTime() {
        return readingTime;
    }

    public int getValueMgDl() {
        return valueMgDl;
    }

    /** Value in mmol/L (mg/dL / 18.0), rounded to one decimal place. */
    public double getValueMmolL() {
        return Math.round(valueMgDl / 18.0 * 10) / 10.0;
    }

    public TrendDirection getTrend() {
        return trend;
    }

    public ReadingSource getSource() {
        return source;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
