package com.szymek.cgm.core.dexcom;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One reading as returned by ReadPublisherLatestGlucoseValues, e.g.
 * {"WT":"Date(1765700700000)","ST":"Date(1765700700000)","DT":"Date(1765700700000+0100)","Value":118,"Trend":"Flat"}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DexcomGlucoseValue(
        @JsonProperty("WT") String wt,
        @JsonProperty("DT") String dt,
        @JsonProperty("Value") int value,
        @JsonProperty("Trend") String trend) {

    private static final Pattern DATE = Pattern.compile("Date\\((\\d+)([+-]\\d{4})?\\)");

    /** Reading time as UTC instant (from WT, the system/UTC timestamp). */
    public Instant timestamp() {
        return parseDate(wt != null ? wt : dt);
    }

    static Instant parseDate(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Missing Dexcom date");
        }
        Matcher m = DATE.matcher(raw);
        if (!m.find()) {
            throw new IllegalArgumentException("Unexpected Dexcom date format: " + raw);
        }
        return Instant.ofEpochMilli(Long.parseLong(m.group(1)));
    }
}
