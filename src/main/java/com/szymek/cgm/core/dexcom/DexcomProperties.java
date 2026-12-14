package com.szymek.cgm.core.dexcom;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param username Dexcom account login (email / username / phone)
 * @param password Dexcom account password
 * @param region   US, OUS (outside US, e.g. Poland) or JP
 * @param baseUrl  optional override of the region's base URL (used in tests)
 */
@ConfigurationProperties("cgm.dexcom")
public record DexcomProperties(String username, String password, DexcomRegion region, String baseUrl) {

    public DexcomProperties {
        if (region == null) {
            region = DexcomRegion.OUS;
        }
    }

    public String effectiveBaseUrl() {
        return baseUrl == null || baseUrl.isBlank() ? region.getBaseUrl() : baseUrl;
    }

    public boolean hasCredentials() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }
}
