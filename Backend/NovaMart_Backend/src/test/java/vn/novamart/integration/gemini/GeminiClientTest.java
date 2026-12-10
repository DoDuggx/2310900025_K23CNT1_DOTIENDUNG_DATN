package vn.novamart.integration.gemini;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import vn.novamart.exception.AiException;
import vn.novamart.exception.AiException.Reason;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiClientTest {
    private static final String HOST = "https://generativelanguage.googleapis.com";
    private static final String URL = HOST + "/v1beta/models/gemini-test:generateContent";
    private static final String TEST_KEY = "mock-key-for-http-header";
    private final ObjectMapper json = new ObjectMapper();
    private MockRestServiceServer server;
    private RestClient.Builder builder;

    @BeforeEach
    void setup() {
        builder = RestClient.builder().baseUrl(HOST);
        server = MockRestServiceServer.bindTo(builder).build();
    }

    @Test
    void authenticatesWithHeaderAndParsesStructuredDecision() throws Exception {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST)).andExpect(header("x-goog-api-key", TEST_KEY))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").exists())
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.productIds.type").value("array"))
                .andRespond(withSuccess(envelope("{\"status\":\"answered\",\"focus\":\"price\",\"productIds\":[\"1\"]}"),
                        MediaType.APPLICATION_JSON));
        var decision = client(TEST_KEY, "gemini-test").select(Map.of("question", "MacBook"));
        assertThat(decision.productIds()).containsExactly("1");
        assertThat(decision.status()).isEqualTo("answered");
        server.verify();
    }

    @Test
    void rejectsMalformedAndUnexpectedStructuredData() throws Exception {
        server.expect(requestTo(URL)).andRespond(withSuccess(envelope(
                "{\"status\":\"answered\",\"focus\":\"price\",\"productIds\":[1],\"price\":1}"), MediaType.APPLICATION_JSON));
        assertFailure(client(TEST_KEY, "gemini-test"), Reason.INVALID_RESPONSE);
        server.verify();
    }

    @Test
    void structuredRecommendationIsBoundToCandidateIdsAndAvailableEvidence() throws Exception {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.productIds.items.enum[0]").value("1"))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.evidenceKeys.items.enum[0]").value("ram"))
                .andRespond(withSuccess(envelope("""
                        {"status":"answered","focus":"recommendation","productIds":["1"],"framing":"priorities","evidenceKeys":["ram"]}
                        """), MediaType.APPLICATION_JSON));
        var plan = client(TEST_KEY, "gemini-test").select(Map.of("candidateIds", List.of("1"),
                "availableEvidenceKeys", List.of("ram")));
        assertThat(plan.framing()).isEqualTo("priorities");
        assertThat(plan.evidenceKeys()).containsExactly("ram");
        server.verify();
    }

    @Test
    void recommendationRejectsAnInventedEvidenceKey() throws Exception {
        server.expect(requestTo(URL)).andRespond(withSuccess(envelope("""
                {"status":"answered","focus":"recommendation","productIds":["1"],"framing":"priorities","evidenceKeys":["fps"]}
                """), MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client(TEST_KEY, "gemini-test").select(Map.of("candidateIds", List.of("1"),
                "availableEvidenceKeys", List.of("ram")))).isInstanceOfSatisfying(AiException.class,
                error -> assertThat(error.reason()).isEqualTo(Reason.INVALID_RESPONSE));
        server.verify();
    }

    @Test
    void rejectsMissingKeyOrModelBeforeSendingRequest() {
        assertFailure(client("", "gemini-test"), Reason.NOT_CONFIGURED);
        assertFailure(client(TEST_KEY, ""), Reason.MODEL_UNAVAILABLE);
        server.verify();
    }

    @Test
    void mapsQuotaAndValidRetryAfterWithoutCopyingUpstreamBody() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", "15").body("redacted upstream failure"));
        assertThatThrownBy(() -> client(TEST_KEY, "gemini-test").select(Map.of())).isInstanceOfSatisfying(
                AiException.class, error -> {
                    assertThat(error.reason()).isEqualTo(Reason.UPSTREAM_LIMIT);
                    assertThat(error.retryAfter()).isEqualTo(15L);
                    assertThat(error).hasMessageNotContaining("redacted upstream failure");
                });
        server.verify();
    }

    @Test
    void mapsReadTimeout() {
        server.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("test timeout")));
        assertFailure(client(TEST_KEY, "gemini-test"), Reason.TIMEOUT);
        server.verify();
    }

    @Test
    void mapsInvalidApiKeyAndUnavailableModel() {
        server.expect(requestTo(URL)).andRespond(withBadRequest()
                .body("{\"error\":{\"details\":[{\"reason\":\"API_KEY_INVALID\"}]}}"));
        server.expect(requestTo(URL)).andRespond(withResourceNotFound());
        assertFailure(client(TEST_KEY, "gemini-test"), Reason.UPSTREAM_AUTH);
        assertFailure(client(TEST_KEY, "gemini-test"), Reason.MODEL_UNAVAILABLE);
        server.verify();
    }

    @Test
    void mapsConnectionFailure() {
        server.expect(requestTo(URL)).andRespond(withException(new java.net.ConnectException("test connection error")));
        assertFailure(client(TEST_KEY, "gemini-test"), Reason.UNAVAILABLE);
        server.verify();
    }

    @Test
    @DisplayName("SAFE-03 Gemini so sánh chỉ trả khóa tiêu chí và ID")
    void parsesGroundedAdvice() throws Exception {
        server.expect(requestTo(URL)).andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.criteria.type").value("array"))
                .andRespond(withSuccess(envelope("{\"criteria\":[\"ram\"],\"preferredProductId\":\"1\",\"accessoryProductIds\":[]}"),
                        MediaType.APPLICATION_JSON));
        var advice = client(TEST_KEY, "gemini-test").advise(Map.of("mode", "comparison"));
        assertThat(advice.criteria()).containsExactly("ram");
        assertThat(advice.preferredProductId()).isEqualTo("1");
        server.verify();
    }

    @Test
    @DisplayName("SAFE-04 Gemini không thể bổ sung thông số hoặc bằng chứng ngoài schema")
    void rejectsFreeFormGroundedAdvice() throws Exception {
        server.expect(requestTo(URL)).andRespond(withSuccess(envelope(
                "{\"criteria\":[\"ram\"],\"preferredProductId\":\"1\",\"accessoryProductIds\":[],\"price\":1}"),
                MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client(TEST_KEY, "gemini-test").advise(Map.of())).isInstanceOfSatisfying(AiException.class,
                exception -> assertThat(exception.reason()).isEqualTo(Reason.INVALID_RESPONSE));
        server.verify();
    }

    @Test
    @DisplayName("CMP-11 So sánh giá thuần chỉ cho phép tiêu chí price")
    void restrictsCriterionForObjectivePrice() throws Exception {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.criteria.items.enum[0]").value("price"))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.criteria.minItems").value(1))
                .andRespond(withSuccess(envelope("{\"criteria\":[\"price\"],\"preferredProductId\":\"\",\"accessoryProductIds\":[]}"),
                        MediaType.APPLICATION_JSON));
        assertThat(client(TEST_KEY, "gemini-test").advise(Map.of("objectivePrice", true)).criteria()).containsExactly("price");
        server.verify();
    }

    @Test
    @DisplayName("AI-14 Hỏi dung lượng RAM cao nhất chỉ cho phép tiêu chí ram")
    void restrictsCriterionForObjectiveRam() throws Exception {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.criteria.items.enum[0]").value("ram"))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.criteria.maxItems").value(1))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.preferredProductId.enum[0]").value(""))
                .andRespond(withSuccess(envelope("{\"criteria\":[\"ram\"],\"preferredProductId\":\"\",\"accessoryProductIds\":[]}"),
                        MediaType.APPLICATION_JSON));
        assertThat(client(TEST_KEY, "gemini-test").advise(Map.of("objectiveRam", true)).criteria()).containsExactly("ram");
        server.verify();
    }

    @Test
    @DisplayName("AI-48 Schema phụ kiện chỉ cho ID đã xác minh và cần ít nhất một lựa chọn")
    void restrictsAccessoriesToVerifiedIds() throws Exception {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.criteria.maxItems").value(0))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.preferredProductId.enum[0]").value(""))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.accessoryProductIds.minItems").value(1))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.accessoryProductIds.maxItems").value(1))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.properties.accessoryProductIds.items.enum[0]").value("9"))
                .andRespond(withSuccess(envelope("{\"criteria\":[],\"preferredProductId\":\"\",\"accessoryProductIds\":[\"9\"]}"),
                        MediaType.APPLICATION_JSON));
        var advice = client(TEST_KEY, "gemini-test").adviseAccessories(Map.of("mode", "accessories"), java.util.List.of("9"));
        assertThat(advice.accessoryProductIds()).containsExactly("9");
        server.verify();
    }

    private GeminiClient client(String key, String model) {
        return new GeminiClient(builder.build(), new GeminiProperties(key, model, Duration.ofSeconds(1),
                Duration.ofSeconds(1), 512, 8, 6, 10, 2), json);
    }

    private static void assertFailure(GeminiClient client, Reason reason) {
        assertThatThrownBy(() -> client.select(Map.of())).isInstanceOfSatisfying(AiException.class,
                error -> assertThat(error.reason()).isEqualTo(reason));
    }

    private String envelope(String text) throws Exception {
        return json.writeValueAsString(Map.of("candidates", List.of(Map.of("finishReason", "STOP", "content",
                Map.of("parts", List.of(Map.of("text", text)))))));
    }
}
