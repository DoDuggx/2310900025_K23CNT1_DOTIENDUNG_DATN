package vn.novamart.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@EnabledIfEnvironmentVariable(named = "NOVAMART_TEST_MYSQL", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "novamart.sepay.enabled=true", "novamart.sepay.webhook-secret=novamart-sepay-test-fixture"
})
@ActiveProfiles("dev")
class SePayMySqlIntegrationTest {
    private static final String ROOT = "/api/v1";
    private static final String SECRET = "novamart-sepay-test-fixture";
    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @Value("${NOVAMART_DEMO_CUSTOMER_PASSWORD}") String customerPassword;
    @Value("${NOVAMART_DEMO_ADMIN_PASSWORD}") String adminPassword;
    private String customer;
    private String admin;
    private long product;

    @BeforeEach
    void provisionFixture() {
        assertThat(jdbc.queryForObject("select database()", String.class)).isEqualTo("novamart_test_sepay");
        customer = token("customer1@novamart.example", customerPassword);
        admin = token("admin@novamart.example", adminPassword);
        String suffix = UUID.randomUUID().toString();
        jdbc.update("""
                insert into products(category_id,slug,name,sku,brand,price,stock_qty,active,gallery,specs)
                values ('accessory',?,'NovaMart SePay QA',?,'NovaMart',120000,10,true,json_array(),json_object())
                """, "sepay-qa-" + suffix, "SP-" + suffix);
        product = jdbc.queryForObject("select id from products where slug=?", Long.class, "sepay-qa-" + suffix);
    }

    @Test
    void signedDepositPaysExactlyOneOrderAndRepeatedDeliveryIsIdempotent() throws Exception {
        Attempt first = order();
        Attempt other = order();
        long event = eventId();
        assertThat(post(webhook(event, first, first.amount(), "in", "0000000001"), 0, true).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(post(webhook(event, first, first.amount(), "in", "0000000001"), 0, true).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(post(webhook(event, other, other.amount(), "in", "0000000001"), 0, true).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(post(webhook(eventId(), first, first.amount(), "in", "0000000001"), 0, true).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(state(first)).isEqualTo("PAID");
        assertThat(state(other)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("select count(*) from payments where sepay_transaction_id=? and paid_at is not null",
                Integer.class, event)).isEqualTo(1);
        assertThat(request(HttpMethod.GET, "/orders/" + first.order(), customer, null).getBody().path("paymentStatus").asText()).isEqualTo("PAID");
        assertThat(request(HttpMethod.GET, "/admin/orders/" + first.order(), admin, null).getBody().path("paymentStatus").asText()).isEqualTo("PAID");
        assertThat(request(HttpMethod.POST, "/orders/" + first.order() + "/cancel", customer, null).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void rejectsWrongAmountCodeAccountAndOutgoingTransfers() throws Exception {
        Attempt payment = order();
        var wrong = new Attempt(payment.order(), "NOVA99999999", payment.amount());
        assertThat(post(webhook(eventId(), payment, payment.amount() - 1, "in", "0000000001"), 0, true)
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(post(webhook(eventId(), wrong, payment.amount(), "in", "0000000001"), 0, true)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(post(webhook(eventId(), payment, payment.amount(), "out", "0000000001"), 0, true)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post(webhook(eventId(), payment, payment.amount(), "in", "0000000002"), 0, true)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(state(payment)).isEqualTo("PENDING");
    }

    @Test
    void rejectsInvalidStaleOrTamperedSignaturesAndDuplicateJsonFields() throws Exception {
        Attempt payment = order();
        String body = webhook(eventId(), payment, payment.amount(), "in", "0000000001");
        assertThat(post(body, 0, false).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(post(body, -301, true).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(post(body, 301, true).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(post(body, 0, true, body + " ").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(post("{\"id\":1," + body.substring(1), 0, true).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(state(payment)).isEqualTo("PENDING");
    }

    @Test
    void rejectsCancelledAndExpiredCodesAndCanRetryWithANewCode() throws Exception {
        Attempt cancelled = order();
        assertThat(request(HttpMethod.POST, "/orders/" + cancelled.order() + "/cancel", customer, null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(post(webhook(eventId(), cancelled, cancelled.amount(), "in", "0000000001"), 0, true)
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Attempt expired = order();
        jdbc.update("update payments set created_at=now() - interval 31 minute where order_id=?", expired.order());
        assertThat(post(webhook(eventId(), expired, expired.amount(), "in", "0000000001"), 0, true)
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        String base = "/orders/" + expired.order() + "/sepay";
        assertThat(request(HttpMethod.GET, base, admin, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(request(HttpMethod.GET, base, customer, null).getBody().path("status").asText()).isEqualTo("EXPIRED");
        JsonNode retry = request(HttpMethod.POST, base + "/retry", customer, null).getBody();
        String code = retry.path("code").asText();
        assertThat(code).matches("NOVA[0-9]{6}").isNotEqualTo(expired.code());
        assertThat(request(HttpMethod.POST, base + "/retry", customer, null).getBody().path("code").asText()).isEqualTo(code);
        assertThat(state(expired)).isEqualTo("EXPIRED");
        Attempt latest = new Attempt(expired.order(), code, expired.amount());
        assertThat(post(webhook(eventId(), latest, latest.amount(), "in", "0000000001"), 0, true).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(state(latest)).isEqualTo("PAID");
    }

    private record Attempt(String order, String code, long amount) {}

    private Attempt order() {
        var headers = headers(customer);
        headers.set("Idempotency-Key", UUID.randomUUID().toString());
        var response = http.exchange(ROOT + "/orders", HttpMethod.POST, new HttpEntity<>(Map.of(
                "recipientName", "NovaMart Test", "recipientPhone", "0901234567", "recipientEmail", "qa@example.test",
                "shippingAddress", "NovaMart QA Sandbox", "paymentMethod", "SEPAY_TEST",
                "items", List.of(Map.of("productId", product, "quantity", 1))), headers), JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String order = response.getBody().path("id").asText();
        var instructions = request(HttpMethod.GET, "/orders/" + order + "/sepay", customer, null).getBody();
        String code = instructions.path("code").asText();
        assertThat(code).matches("NOVA[0-9]{6}");
        long amount = instructions.path("amount").asLong();
        assertThat(amount).isEqualTo(response.getBody().path("totalAmount").asLong());
        return new Attempt(order, code, amount);
    }

    private long eventId() { return UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE; }

    private String state(Attempt attempt) {
        return jdbc.queryForObject("select status from payments where provider='SEPAY_TEST' and transaction_ref=?",
                String.class, attempt.code());
    }

    private String webhook(long id, Attempt payment, long amount, String direction, String account) throws Exception {
        return json.writeValueAsString(Map.of("id", id, "gateway", "MBBank", "accountNumber", account, "code", payment.code(),
                "transferType", direction, "transferAmount", amount, "content", payment.code() + " Kiểm thử"));
    }

    private ResponseEntity<JsonNode> post(String body, long offset, boolean valid) throws Exception {
        return post(body, offset, valid, body);
    }

    private ResponseEntity<JsonNode> post(String signed, long offset, boolean valid, String body) throws Exception {
        var headers = headers(null);
        String timestamp = Long.toString(Instant.now().getEpochSecond() + offset);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal((timestamp + "." + signed).getBytes(StandardCharsets.UTF_8)));
        headers.set("X-SePay-Timestamp", timestamp);
        headers.set("X-SePay-Signature", "sha256=" + (valid ? signature : "0".repeat(64)));
        return http.exchange(ROOT + "/payments/sepay/webhook", HttpMethod.POST,
                new HttpEntity<>(body.getBytes(StandardCharsets.UTF_8), headers), JsonNode.class);
    }

    private String token(String email, String password) {
        return request(HttpMethod.POST, "/auth/login", null, Map.of("email", email, "password", password))
                .getBody().path("accessToken").asText();
    }

    private ResponseEntity<JsonNode> request(HttpMethod method, String endpoint, String token, Object payload) {
        return http.exchange(ROOT + endpoint, method, new HttpEntity<>(payload, headers(token)), JsonNode.class);
    }

    private static HttpHeaders headers(String token) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) headers.setBearerAuth(token);
        return headers;
    }
}
