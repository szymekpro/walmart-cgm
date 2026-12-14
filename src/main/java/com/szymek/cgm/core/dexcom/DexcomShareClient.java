package com.szymek.cgm.core.dexcom;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

/**
 * Minimal client for the (unofficial) Dexcom Share API, the same one used by the Dexcom Follow app and pydexcom.
 * Flow: AuthenticatePublisherAccount -> accountId, LoginPublisherAccountById -> sessionId,
 * ReadPublisherLatestGlucoseValues -> readings (max 24 h / 288 values).
 */
@Slf4j
@Component
public class DexcomShareClient {

    public static final int MAX_MINUTES = 1440;
    public static final int MAX_COUNT = 288;

    private final DexcomProperties properties;
    private final RestClient restClient;

    private String accountId;
    private String sessionId;

    public DexcomShareClient(DexcomProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        this.restClient = builder
                .baseUrl(properties.effectiveBaseUrl())
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /** Latest readings, newest first, within the last {@code minutes} (max 1440). */
    public synchronized List<DexcomGlucoseValue> latestReadings(int minutes, int maxCount) {
        if (!properties.hasCredentials()) {
            throw new IllegalStateException("Dexcom credentials missing: set DEXCOM_USER and DEXCOM_PASS");
        }
        if (sessionId == null) {
            login();
        }
        try {
            return readReadings(minutes, maxCount);
        } catch (DexcomException e) {
            if (!e.isSessionProblem()) {
                throw e;
            }
            log.info("Dexcom session expired ({}), logging in again", e.getCode());
            login();
            return readReadings(minutes, maxCount);
        }
    }

    private List<DexcomGlucoseValue> readReadings(int minutes, int maxCount) {
        DexcomGlucoseValue[] values = post(
                "/Publisher/ReadPublisherLatestGlucoseValues?sessionId={sessionId}&minutes={minutes}&maxCount={maxCount}",
                Map.of(),
                DexcomGlucoseValue[].class,
                sessionId, Math.min(minutes, MAX_MINUTES), Math.min(maxCount, MAX_COUNT));
        return values == null ? List.of() : List.of(values);
    }

    private void login() {
        if (accountId == null) {
            accountId = postForId("/General/AuthenticatePublisherAccount", Map.of(
                    "accountName", properties.username(),
                    "password", properties.password(),
                    "applicationId", properties.region().getApplicationId()));
        }
        sessionId = postForId("/General/LoginPublisherAccountById", Map.of(
                "accountId", accountId,
                "password", properties.password(),
                "applicationId", properties.region().getApplicationId()));
        log.info("Logged in to Dexcom Share ({})", properties.region());
    }

    /** Dexcom returns IDs as a bare JSON string, e.g. "afc305b5-...", so strip the quotes. */
    private String postForId(String uri, Map<String, ?> body) {
        String raw = post(uri, body, String.class);
        if (raw == null || raw.isBlank()) {
            throw new DexcomException("EmptyResponse", "No id returned from " + uri);
        }
        return raw.trim().replace("\"", "");
    }

    private <T> T post(String uri, Map<String, ?> body, Class<T> type, Object... uriVars) {
        try {
            return restClient.post()
                    .uri(uri, uriVars)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(type);
        } catch (RestClientResponseException e) {
            DexcomError error = e.getResponseBodyAs(DexcomError.class);
            if (error != null && error.code() != null) {
                throw new DexcomException(error.code(), error.message());
            }
            throw e;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record DexcomError(@JsonProperty("Code") String code, @JsonProperty("Message") String message) {
    }
}
