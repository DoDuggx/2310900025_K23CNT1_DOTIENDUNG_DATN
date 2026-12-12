package vn.novamart.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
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
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class CommerceMySqlIntegrationTest {
    private static final String ROOT = "/api/v1";
    @Autowired private TestRestTemplate http;
    @Autowired private JdbcTemplate jdbc;
    @Value("${NOVAMART_DEMO_CUSTOMER_PASSWORD}") private String customerPassword;
    @Value("${NOVAMART_DEMO_ADMIN_PASSWORD}") private String adminPassword;
    private String customer;
    private String admin;

    @BeforeEach
    void authenticate() {
        customer = login("customer1@novamart.example", customerPassword);
        admin = login("admin@novamart.example", adminPassword);
    }

    @Test
    void cartReadsMySqlAndQuotesBothVouchersAndShipping() {
        long product = product(1_250_010, 5, true);
        try {
            expect(HttpMethod.POST, "/cart/items", customer, item(product, 1), HttpStatus.OK);
            expect(HttpMethod.PUT, "/cart/items/" + product, customer, Map.of("quantity", 2), HttpStatus.OK);
            var cart = expect(HttpMethod.GET, "/cart", customer, null, HttpStatus.OK);
            assertThat(cart.path("items").findValuesAsText("id")).contains(Long.toString(product));

            var nova = quote(product, 1, " nova10 ", HttpStatus.OK);
            assertThat(nova.path("discount").asLong()).isEqualTo(125_001);
            assertThat(nova.path("shipping").asLong()).isEqualTo(30_000);
            assertThat(nova.path("total").asLong()).isEqualTo(1_155_009);
            var tech = quote(product, 1, "TECH5", HttpStatus.OK);
            assertThat(tech.path("discount").asLong()).isEqualTo(62_501);
            assertThat(tech.path("total").asLong()).isEqualTo(1_217_509);
            var freeShipping = quote(product, 2, "NOVA10", HttpStatus.OK);
            assertThat(freeShipping.path("shipping").asLong()).isZero();
            assertThat(freeShipping.path("total").asLong()).isEqualTo(2_250_018);
            quote(product, 1, "WRONG", HttpStatus.BAD_REQUEST);
            expect(HttpMethod.DELETE, "/cart/items/" + product, customer, null, HttpStatus.OK);
            assertThat(expect(HttpMethod.GET, "/cart", customer, null, HttpStatus.OK)
                    .path("items").findValuesAsText("id")).doesNotContain(Long.toString(product));
        } finally {
            expect(HttpMethod.DELETE, "/cart/items/" + product, customer, null, HttpStatus.OK);
            retireProduct(product);
        }
    }

    @Test
    void capsVoucherAndRejectsUnavailableOrExcessStock() {
        long available = product(12_000_000, 1, true);
        long soldOut = product(2_000_000, 0, true);
        long inactive = product(2_000_000, 5, false);
        try {
            assertThat(quote(available, 1, "NOVA10", HttpStatus.OK).path("discount").asLong()).isEqualTo(1_000_000);
            assertThat(quote(available, 1, "NOVA10", HttpStatus.OK).path("total").asLong()).isEqualTo(11_000_000);
            assertThat(quote(available, 1, "TECH5", HttpStatus.OK).path("total").asLong()).isEqualTo(11_400_000);
            for (long id : new long[] {available, soldOut, inactive}) {
                order(id, id == available ? 2 : 1, "COD", UUID.randomUUID().toString(), customer, HttpStatus.CONFLICT);
            }
            assertThat(stock(available)).isEqualTo(1);
            assertThat(stock(soldOut)).isZero();
            assertThat(stock(inactive)).isEqualTo(5);
        } finally {
            retireProduct(available);
            retireProduct(soldOut);
        }
    }

    @Test
    void replaysSameOrderWithoutConsumingCartOrStockAgainAndCancelsOnce() {
        long product = product(2_000_000, 4, true);
        String key = UUID.randomUUID().toString();
        String id = null;
        try {
            expect(HttpMethod.POST, "/cart/items", customer, item(product, 2), HttpStatus.OK);
            var order = order(product, 2, "COD", key, customer, HttpStatus.CREATED);
            id = order.path("id").asText();
            assertThat(order.path("totalAmount").asLong()).isEqualTo(4_000_000);
            assertThat(order.path("orderCode").asText()).startsWith("NM-");
            assertThat(stock(product)).isEqualTo(2);
            assertThat(expect(HttpMethod.GET, "/cart", customer, null, HttpStatus.OK).path("items")
                    .findValuesAsText("id")).doesNotContain(Long.toString(product));
            assertThat(order(product, 2, "COD", key, customer, HttpStatus.CREATED).path("id").asText()).isEqualTo(id);
            order(product, 1, "COD", key, customer, HttpStatus.CONFLICT);
            assertThat(stock(product)).isEqualTo(2);
            expect(HttpMethod.POST, "/orders/" + id + "/cancel", customer, null, HttpStatus.OK);
            expect(HttpMethod.POST, "/orders/" + id + "/cancel", customer, null, HttpStatus.OK);
            assertThat(stock(product)).isEqualTo(4);
            assertThat(expect(HttpMethod.GET, "/orders/" + id, customer, null, HttpStatus.OK)
                    .path("paymentStatus").asText()).isEqualTo("EXPIRED");
        } finally {
            if (id != null) request(HttpMethod.POST, "/orders/" + id + "/cancel", customer, null, null);
            expect(HttpMethod.DELETE, "/cart/items/" + product, customer, null, HttpStatus.OK);
            retireProduct(product);
        }
    }

    @Test
    void simultaneousRequestsWithTheSameKeyCreateOnlyOneOrder() throws Exception {
        long product = product(2_000_000, 2, true);
        String key = UUID.randomUUID().toString();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var readiness = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> competing(product, customer, readiness, start, key));
            var second = executor.submit(() -> competing(product, customer, readiness, start, key));
            assertThat(readiness.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            var original = first.get(15, TimeUnit.SECONDS);
            var replay = second.get(15, TimeUnit.SECONDS);
            assertThat(original.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            String id = original.getBody().path("id").asText();
            assertThat(replay.getBody().path("id").asText()).isEqualTo(id);
            assertThat(jdbc.queryForObject("select count(*) from orders where idempotency_key=?", Long.class, key))
                    .isEqualTo(1);
            assertThat(jdbc.queryForObject("select count(*) from payments where order_id=?", Long.class, id))
                    .isEqualTo(1);
            assertThat(stock(product)).isEqualTo(1);
        } finally {
            for (Long orderId : jdbc.queryForList("select id from orders where idempotency_key=?", Long.class, key)) {
                request(HttpMethod.POST, "/orders/" + orderId + "/cancel", customer, null, null);
            }
            retireProduct(product);
        }
    }

    @Test
    void rejectsRetiredPaymentWritesAndPreservesLegacyPaymentHistory() {
        long product = product(2_400_000, 1, true);
        String id = legacyOrder(product, UUID.randomUUID().toString());
        jdbc.update("""
                insert into payments(order_id,provider,transaction_ref,amount,status,paid_at)
                values (?,'SIMULATED',?,2400000,'FAILED',null),
                       (?,'SIMULATED',?,2400000,'PAID',CURRENT_TIMESTAMP(6))
                """, id, UUID.randomUUID().toString(), id, UUID.randomUUID().toString());
        long paymentId = jdbc.queryForObject("select max(id) from payments where order_id=?", Long.class, id);
        var paymentRows = jdbc.queryForList("select * from payments where order_id=? order by id", id);
        try {
            String rejectedKey = UUID.randomUUID().toString();
            order(product, 1, "SIMULATED", rejectedKey, customer, HttpStatus.BAD_REQUEST);
            assertThat(jdbc.queryForObject("select count(*) from orders where idempotency_key=?", Integer.class, rejectedKey))
                    .isZero();
            assertThat(stock(product)).isEqualTo(1);
            expect(HttpMethod.POST, "/payments/initiate", customer,
                    Map.of("orderId", id, "provider", "SIMULATED"), HttpStatus.FORBIDDEN);
            for (String outcome : List.of("SUCCESS", "FAILURE")) {
                expect(HttpMethod.POST, "/payments/" + paymentId + "/simulate", customer,
                        Map.of("outcome", outcome), HttpStatus.FORBIDDEN);
            }

            var paid = expect(HttpMethod.GET, "/orders/" + id, customer, null, HttpStatus.OK);
            assertThat(paid.path("paymentMethod").asText()).isEqualTo("SIMULATED");
            assertThat(paid.path("paymentStatus").asText()).isEqualTo("PAID");
            assertThat(paid.path("payments").findValuesAsText("status")).containsExactly("PAID", "FAILED");
            var adminOrder = expect(HttpMethod.GET, "/admin/orders/" + id, admin, null, HttpStatus.OK);
            assertThat(adminOrder.path("payments")).isEqualTo(paid.path("payments"));
            var cancelled = expect(HttpMethod.POST, "/orders/" + id + "/cancel", customer, null, HttpStatus.OK);
            assertThat(cancelled.path("status").asText()).isEqualTo("CANCELLED");
            assertThat(jdbc.queryForList("select * from payments where order_id=? order by id", id))
                    .isEqualTo(paymentRows);
            assertThat(stock(product)).isEqualTo(2);
        } finally {
            request(HttpMethod.POST, "/orders/" + id + "/cancel", customer, null, null);
            retireProduct(product);
        }
    }

    @Test
    void cancellingLegacyOrderWithoutPaymentRestoresStockWithoutCreatingTransaction() {
        long product = product(2_400_000, 1, true);
        String key = UUID.randomUUID().toString();
        try {
            String id = legacyOrder(product, key);
            var order = expect(HttpMethod.GET, "/orders/" + id, customer, null, HttpStatus.OK);
            assertThat(order.path("paymentStatus").asText()).isEqualTo("PENDING");
            assertThat(stock(product)).isEqualTo(1);
            var cancelled = expect(HttpMethod.POST, "/orders/" + id + "/cancel", customer, null, HttpStatus.OK);
            assertThat(cancelled.path("status").asText()).isEqualTo("CANCELLED");
            assertThat(cancelled.path("paymentStatus").asText()).isEqualTo("EXPIRED");
            assertThat(cancelled.path("payments").size()).isZero();
            var fromHistory = expect(HttpMethod.GET, "/orders", customer, null, HttpStatus.OK)
                    .path("content").valueStream().filter(entry -> id.equals(entry.path("id").asText())).findFirst();
            assertThat(fromHistory).hasValueSatisfying(entry ->
                    assertThat(entry.path("paymentStatus").asText()).isEqualTo("EXPIRED"));
            assertThat(stock(product)).isEqualTo(2);
        } finally {
            for (Long orderId : jdbc.queryForList("select id from orders where idempotency_key=?", Long.class, key)) {
                request(HttpMethod.POST, "/orders/" + orderId + "/cancel", customer, null, null);
            }
            retireProduct(product);
        }
    }

    @Test
    void preventsOversellingBetweenCustomersAndEnforcesOrderOwnershipAndAdminTransitions() throws Exception {
        long product = product(2_000_000, 1, true);
        String otherEmail = "commerce-test-" + UUID.randomUUID() + "@novamart.example";
        String password = UUID.randomUUID().toString();
        expect(HttpMethod.POST, "/auth/register", null,
                Map.of("email", otherEmail, "fullName", "Customer Test", "password", password), HttpStatus.CREATED);
        String other = login(otherEmail, password);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var readiness = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> competing(product, customer, readiness, start));
            var second = executor.submit(() -> competing(product, other, readiness, start));
            assertThat(readiness.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            var a = first.get(15, TimeUnit.SECONDS);
            var b = second.get(15, TimeUnit.SECONDS);
            assertThat(List.of(a.getStatusCode(), b.getStatusCode()))
                    .containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);
            var winner = a.getStatusCode() == HttpStatus.CREATED ? a : b;
            String owner = winner == a ? customer : other;
            String stranger = winner == a ? other : customer;
            String id = winner.getBody().path("id").asText();
            String code = winner.getBody().path("orderCode").asText();

            assertThat(stock(product)).isZero();
            expect(HttpMethod.GET, "/orders/" + id, stranger, null, HttpStatus.NOT_FOUND);
            expect(HttpMethod.POST, "/orders/" + id + "/cancel", stranger, null, HttpStatus.NOT_FOUND);
            assertThat(expect(HttpMethod.GET, "/orders", owner, null, HttpStatus.OK)
                    .path("content").findValuesAsText("id")).contains(id);
            expect(HttpMethod.GET, "/admin/orders", owner, null, HttpStatus.FORBIDDEN);
            assertThat(expect(HttpMethod.GET, "/admin/orders?keyword=" + code + "&status=PENDING", admin, null, HttpStatus.OK)
                    .path("totalElements").asInt()).isEqualTo(1);
            update(id, "COMPLETED", HttpStatus.CONFLICT);
            update(id, "CONFIRMED", HttpStatus.OK);
            update(id, "SHIPPING", HttpStatus.OK);
            var complete = update(id, "COMPLETED", HttpStatus.OK);
            assertThat(complete.path("paymentStatus").asText()).isEqualTo("PAID");
            update(id, "CANCELLED", HttpStatus.CONFLICT);
            assertThat(expect(HttpMethod.GET, "/admin/dashboard", admin, null, HttpStatus.OK)
                    .path("completedRevenue").asLong()).isGreaterThanOrEqualTo(2_000_000);
        } finally {
            jdbc.update("update users set enabled=false where email=?", otherEmail);
            retireProduct(product);
        }
    }

    private ResponseEntity<JsonNode> competing(long product, String token, CountDownLatch readiness,
                                                CountDownLatch start) throws InterruptedException {
        return competing(product, token, readiness, start, UUID.randomUUID().toString());
    }

    private ResponseEntity<JsonNode> competing(long product, String token, CountDownLatch readiness,
                                                CountDownLatch start, String key) throws InterruptedException {
        readiness.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent requests did not start");
        return request(HttpMethod.POST, "/orders", token, payload(product, 1, "COD"), key);
    }

    private Map<String, Object> item(long id, int quantity) { return Map.of("productId", id, "quantity", quantity); }

    private JsonNode quote(long product, int count, String voucher, HttpStatus expected) {
        return expect(HttpMethod.POST, "/checkout/quote", customer,
                Map.of("items", List.of(item(product, count)), "voucherCode", voucher), expected);
    }

    private Map<String, Object> payload(long product, int qty, String method) {
        return Map.of("items", List.of(item(product, qty)), "paymentMethod", method, "totalAmount", 1,
                "recipientName", "Khách kiểm thử", "recipientPhone", "0900000001",
                "recipientEmail", "commerce@example.test", "shippingAddress", "Địa chỉ minh họa NovaMart");
    }

    private JsonNode order(long product, int qty, String method, String key, String token, HttpStatus status) {
        var result = request(HttpMethod.POST, "/orders", token, payload(product, qty, method), key);
        assertThat(result.getStatusCode()).isEqualTo(status);
        return result.getBody();
    }

    private String legacyOrder(long product, String key) {
        String code = "LEGACY-" + UUID.randomUUID().toString().replace("-", "");
        jdbc.update("""
                insert into orders(user_id,order_code,recipient_name,recipient_phone,recipient_email,shipping_address,
                                   subtotal,discount_amount,shipping_fee,total_amount,payment_method,idempotency_key,request_hash)
                select id,?,'Legacy QA','0900000001','commerce@example.test','Địa chỉ minh họa NovaMart',
                       2400000,0,0,2400000,'SIMULATED',?,repeat('a',64)
                from users where email='customer1@novamart.example'
                """, code, key);
        long id = jdbc.queryForObject("select id from orders where order_code=?", Long.class, code);
        jdbc.update("""
                insert into order_items(order_id,product_id,product_name,product_sku,unit_price,quantity)
                select ?,id,name,sku,price,1 from products where id=?
                """, id, product);
        return Long.toString(id);
    }

    private JsonNode update(String order, String status, HttpStatus expected) {
        return expect(HttpMethod.PUT, "/admin/orders/" + order + "/status", admin, Map.of("status", status), expected);
    }

    private long product(long price, int quantity, boolean active) {
        String suffix = UUID.randomUUID().toString();
        jdbc.update("""
                insert into products(category_id,slug,name,sku,brand,price,stock_qty,active,gallery,specs)
                values('accessory',?,'NovaMart Commerce Test',?,'NovaMart',?,?,?,json_array(),json_object())
                """, "commerce-test-" + suffix, "CT-" + suffix, price, quantity, active);
        return jdbc.queryForObject("select id from products where slug=?", Long.class, "commerce-test-" + suffix);
    }

    private int stock(long product) {
        return jdbc.queryForObject("select stock_qty from products where id=?", Integer.class, product);
    }

    private void retireProduct(long id) { jdbc.update("update products set active=false where id=?", id); }

    private String login(String email, String password) {
        return expect(HttpMethod.POST, "/auth/login", null, Map.of("email", email, "password", password), HttpStatus.OK)
                .path("accessToken").asText();
    }

    private JsonNode expect(HttpMethod method, String endpoint, String token, Object payload, HttpStatus expected) {
        var response = request(method, endpoint, token, payload, null);
        assertThat(response.getStatusCode()).isEqualTo(expected);
        return response.getBody();
    }

    private ResponseEntity<JsonNode> request(HttpMethod method, String endpoint, String token, Object payload, String key) {
        var headers = new HttpHeaders();
        if (token != null) headers.setBearerAuth(token);
        if (key != null) headers.set("Idempotency-Key", key);
        return http.exchange(ROOT + endpoint, method, new HttpEntity<>(payload, headers), JsonNode.class);
    }
}
