package com.szymek.cgm.core.dexcom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestToUriTemplate;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DexcomShareClientTests {

    private static final String BASE = DexcomRegion.OUS.getBaseUrl();
    private static final String ACCOUNT = "\"afc305b5-fa79-4a3f-b61e-067446a1190e\"";
    private static final String SESSION_1 = "\"11111111-1111-1111-1111-111111111111\"";
    private static final String SESSION_2 = "\"22222222-2222-2222-2222-222222222222\"";
    private static final String READINGS = """
            [{"WT":"Date(1765731900000)","ST":"Date(1765731900000)","DT":"Date(1765731900000+0100)","Value":118,"Trend":"FortyFiveUp"},
             {"WT":"Date(1765731600000)","ST":"Date(1765731600000)","DT":"Date(1765731600000+0100)","Value":112,"Trend":"Flat"}]
            """;

    private MockRestServiceServer server;
    private DexcomShareClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new DexcomShareClient(new DexcomProperties("user", "pass", DexcomRegion.OUS, null), builder);
    }

    @Test
    void logsInAndReadsReadings() {
        expectAuthenticate();
        expectLogin(SESSION_1);
        server.expect(once(), requestTo(BASE + "/Publisher/ReadPublisherLatestGlucoseValues?sessionId=11111111-1111-1111-1111-111111111111&minutes=1440&maxCount=288"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(READINGS, MediaType.APPLICATION_JSON));

        List<DexcomGlucoseValue> values = client.latestReadings(1440, 288);

        assertThat(values).hasSize(2);
        assertThat(values.getFirst().value()).isEqualTo(118);
        assertThat(values.getFirst().trend()).isEqualTo("FortyFiveUp");
        assertThat(values.getFirst().timestamp()).isEqualTo(Instant.ofEpochMilli(1765731900000L));
        server.verify();
    }

    @Test
    void reLoginsWhenSessionExpired() {
        expectAuthenticate();
        expectLogin(SESSION_1);
        server.expect(once(), requestToUriTemplate(BASE + "/Publisher/ReadPublisherLatestGlucoseValues?sessionId={s}&minutes=60&maxCount=12", "11111111-1111-1111-1111-111111111111"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"Code\":\"SessionNotValid\",\"Message\":\"Session not active or timed out\"}"));
        expectLogin(SESSION_2);
        server.expect(once(), requestToUriTemplate(BASE + "/Publisher/ReadPublisherLatestGlucoseValues?sessionId={s}&minutes=60&maxCount=12", "22222222-2222-2222-2222-222222222222"))
                .andRespond(withSuccess(READINGS, MediaType.APPLICATION_JSON));

        assertThat(client.latestReadings(60, 12)).hasSize(2);
        server.verify();
    }

    @Test
    void reportsBadPassword() {
        server.expect(once(), requestTo(BASE + "/General/AuthenticatePublisherAccount"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"Code\":\"AccountPasswordInvalid\",\"Message\":\"Bad password\"}"));

        assertThatThrownBy(() -> client.latestReadings(60, 12))
                .isInstanceOf(DexcomException.class)
                .hasMessageContaining("AccountPasswordInvalid");
    }

    private void expectAuthenticate() {
        server.expect(once(), requestTo(BASE + "/General/AuthenticatePublisherAccount"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.accountName").value("user"))
                .andExpect(jsonPath("$.applicationId").value(DexcomRegion.OUS.getApplicationId()))
                .andRespond(withSuccess(ACCOUNT, MediaType.APPLICATION_JSON));
    }

    private void expectLogin(String session) {
        server.expect(once(), requestTo(BASE + "/General/LoginPublisherAccountById"))
                .andExpect(jsonPath("$.accountId").value("afc305b5-fa79-4a3f-b61e-067446a1190e"))
                .andRespond(withSuccess(session, MediaType.APPLICATION_JSON));
    }
}
