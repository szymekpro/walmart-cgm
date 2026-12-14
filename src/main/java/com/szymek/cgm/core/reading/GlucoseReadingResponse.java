package com.szymek.cgm.core.reading;

import java.time.Instant;

public record GlucoseReadingResponse(Instant time, int valueMgDl, double valueMmolL, TrendDirection trend) {

    public static GlucoseReadingResponse from(GlucoseReading reading) {
        return new GlucoseReadingResponse(reading.getReadingTime(), reading.getValueMgDl(), reading.getValueMmolL(), reading.getTrend());
    }
}
