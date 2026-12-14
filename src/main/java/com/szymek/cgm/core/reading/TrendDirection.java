package com.szymek.cgm.core.reading;

/**
 * Trend arrow as reported by Dexcom Share ("Trend" field).
 */
public enum TrendDirection {
    NONE,
    DOUBLE_UP,
    SINGLE_UP,
    FORTY_FIVE_UP,
    FLAT,
    FORTY_FIVE_DOWN,
    SINGLE_DOWN,
    DOUBLE_DOWN,
    NOT_COMPUTABLE,
    RATE_OUT_OF_RANGE;

    /** Maps Dexcom names such as "FortyFiveUp" to the enum; unknown values become NONE. */
    public static TrendDirection fromDexcom(String value) {
        if (value == null || value.isBlank()) {
            return NONE;
        }
        String normalized = value.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase();
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}
