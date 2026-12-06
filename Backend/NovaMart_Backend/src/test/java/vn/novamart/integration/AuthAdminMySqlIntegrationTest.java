package vn.novamart.integration;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import vn.novamart.security.JwtConfig;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "NOVAMART_TEST_MYSQL", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class AuthAdminMySqlIntegrationTest {
    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String ME = "/api/v1/auth/me";
    private static final String ADMIN = "/api/v1/admin/products";
    private static final String CATALOG = "/api/v1/products";
    private static final String ADMIN_EMAIL = "admin@novamart.example";
    private static final String CUSTOMER_EMAIL = "customer1@novamart.example";
    @Autowired private TestRestTemplate http;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtEncoder jwtEncoder;
    @Value("${NOVAMART_DEMO_ADMIN_PASSWORD:}") private String adminPassword;
    @Value("${NOVAMART_DEMO_CUSTOMER_PASSWORD:}") private String customerPassword;

    @Test
    void registrationUsesCustomerRoleAndRejectsDuplicateEmail() {
        String email = "verify-" + UUID.randomUUID() + "@novamart.example";
        String password = UUID.randomUUID().toString();
        var input = Map.of("fullName", "Kiểm thử NovaMart", "email", email, "password", password, "role", "ADMIN");
        try {
            var response = http.postForEntity(REGISTER, input, JsonNode.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(response.getBody().path("role").asText()).isEqualTo("CUSTOMER");
            assertThat(response.getBody().has("passwordHash")).isFalse();
            assertThat(jdbc.queryForObject("select left(password_hash, 7) from users where email=?", String.class, email))
                    .isEqualTo("$2a$12$");
            assertThat(http.postForEntity(REGISTER, input, JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(http.postForEntity(REGISTER, Map.of("email", "not-email"), JsonNode.class).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);
            var blankPassword = Map.of("fullName", "Khách thử nghiệm", "email", email, "password", "        ");
            assertThat(http.postForEntity(REGISTER, blankPassword, JsonNode.class).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);
            var session = login(email, password);
            assertThat(request(HttpMethod.GET, ME, session.path("accessToken").asText(), null).getStatusCode())
                    .isEqualTo(HttpStatus.OK);
        } finally {
            jdbc.update("update users set enabled = false where email = ?", email);
        }
    }

    @Test
    void demoAccountsCanLoginAndReceiveDifferentPermissions() {
        var customer = login(CUSTOMER_EMAIL, customerPassword);
        var admin = login(ADMIN_EMAIL, adminPassword);
        assertThat(customer.path("user").path("role").asText()).isEqualTo("CUSTOMER");
        assertThat(admin.path("user").path("role").asText()).isEqualTo("ADMIN");
        assertThat(request(HttpMethod.GET, ADMIN, customer.path("accessToken").asText(), null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(request(HttpMethod.GET, ADMIN, admin.path("accessToken").asText(), null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(request(HttpMethod.GET, ADMIN, null, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.postForEntity(LOGIN, Map.of("email", ADMIN_EMAIL, "password", UUID.randomUUID().toString()),
                JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsMalformedAndExpiredJwt() {
        var admin = login(ADMIN_EMAIL, adminPassword);
        var validToken = admin.path("accessToken").asText();
        assertThat(request(HttpMethod.GET, ME, validToken, null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(request(HttpMethod.GET, ME, "bad.jwt.value", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(JwtConfig.ISSUER).audience(List.of(JwtConfig.AUDIENCE))
                .subject(admin.path("user").path("id").asText()).issuedAt(now.minusSeconds(120))
                .expiresAt(now.minusSeconds(1)).build();
        var expired = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        assertThat(request(HttpMethod.GET, ME, expired.getTokenValue(), null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void adminWritesAppearInCatalogAndDeactivationPreservesProductRow() {
        String token = login(ADMIN_EMAIL, adminPassword).path("accessToken").asText();
        String suffix = UUID.randomUUID().toString().substring(0, 12);
        String slug = "verify-" + suffix;
        var input = new LinkedHashMap<String, Object>();
        input.put("slug", slug);
        input.put("sku", "VERIFY-" + suffix);
        input.put("name", "Sản phẩm kiểm thử " + suffix);
        input.put("brand", "NovaMart");
        input.put("categoryId", "laptop");
        input.put("price", 1500000);
        input.put("stockQty", 4);
        input.put("active", true);
        input.put("specs", Map.of("RAM", "16GB"));
        var badPrice = new LinkedHashMap<>(input);
        badPrice.put("price", -1);
        var badStock = new LinkedHashMap<>(input);
        badStock.put("stockQty", -1);
        assertThat(request(HttpMethod.POST, ADMIN, token, badPrice).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(request(HttpMethod.POST, ADMIN, token, badStock).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        var result = request(HttpMethod.POST, ADMIN, token, input);
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String id = result.getBody().path("id").asText();
        try {
            assertThat(http.getForEntity(CATALOG + "/by-slug/" + slug, JsonNode.class).getStatusCode())
                    .isEqualTo(HttpStatus.OK);
            var duplicate = new LinkedHashMap<>(input);
            duplicate.put("slug", slug + "-copy");
            assertThat(request(HttpMethod.POST, ADMIN, token, duplicate).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            duplicate.put("slug", slug);
            duplicate.put("sku", "OTHER-" + suffix);
            assertThat(request(HttpMethod.POST, ADMIN, token, duplicate).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            input.put("price", 1600000);
            input.put("stockQty", 8);
            input.put("categoryId", "accessory");
            input.put("specs", Map.of("RAM", "32GB"));
            assertThat(request(HttpMethod.PUT, ADMIN + "/" + id, token, input).getStatusCode()).isEqualTo(HttpStatus.OK);
            var detail = http.getForObject(CATALOG + "/" + id, JsonNode.class);
            assertThat(detail.path("price").asInt()).isEqualTo(1600000);
            assertThat(detail.path("stockQty").asInt()).isEqualTo(8);
            assertThat(detail.path("categoryId").asText()).isEqualTo("accessory");
            assertThat(detail.path("specs").path("RAM").asText()).isEqualTo("32GB");
            assertThat(request(HttpMethod.DELETE, ADMIN + "/" + id, token, null).getStatusCode())
                    .isEqualTo(HttpStatus.NO_CONTENT);
            assertThat(http.getForEntity(CATALOG + "/" + id, JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(jdbc.queryForObject("select active from products where id=?", Boolean.class, id)).isFalse();
        } finally {
            jdbc.update("update products set active = false where id = ? and slug = ?", id, slug);
        }
    }

    private JsonNode login(String email, String password) {
        var response = http.postForEntity(LOGIN, Map.of("email", email, "password", password), JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ResponseEntity<JsonNode> request(HttpMethod method, String path, String token, Object payload) {
        var headers = new HttpHeaders();
        if (token != null) headers.setBearerAuth(token);
        return http.exchange(path, method, new HttpEntity<>(payload, headers), JsonNode.class);
    }
}
