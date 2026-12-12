package vn.novamart.integration;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import vn.novamart.dto.ProductPageResponse;
import vn.novamart.dto.ProductResponse;
import vn.novamart.repository.ProductCompatibilityRepository;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "NOVAMART_TEST_MYSQL", matches = "true")
@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogMySqlIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Flyway flyway;
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private ProductCompatibilityRepository compatibility;

    @Test
    void validatesMigrationsAndDevelopmentSeed() {
        flyway.validate();
        assertThat(jdbc.queryForObject("select database()", String.class)).isEqualTo(System.getenv("NOVAMART_TEST_SCHEMA"));
        assertThat(jdbc.queryForObject("""
                select count(*) from information_schema.tables where table_schema = database()
                and table_name in ('users','categories','products','carts','cart_items','orders',
                                   'order_items','payments','ai_consultations')
                """, Integer.class)).isEqualTo(9);
        for (String table : List.of("categories", "products", "users")) {
            assertThat(jdbc.queryForObject("select count(*) from " + table, Integer.class)).isGreaterThanOrEqualTo(12);
        }
        assertThat(jdbc.queryForObject("""
                select count(*) from users where role in ('CUSTOMER', 'ADMIN')
                    and char_length(password_hash) = 60 and left(password_hash, 7) = '$2a$12$'
                """, Integer.class)).isGreaterThanOrEqualTo(12);
    }

    @Test
    @DisplayName("DB-01 V5 kiểm chứng quan hệ hai khóa ngoại và metadata nguồn từ MySQL")
    void readsVerifiedCompatibilityFromMysql() {
        flyway.validate();
        assertThat(flyway.info().applied()).anySatisfy(migration -> {
            assertThat(migration.getVersion().getVersion()).isEqualTo("5");
            assertThat(migration.getState().isApplied()).isTrue();
        });
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM product_compatibility", Integer.class)).isEqualTo(7);
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS
                WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'product_compatibility'
                """, Integer.class)).isEqualTo(2);
        long mac = jdbc.queryForObject("SELECT id FROM products WHERE sku='APL-MBP14-M4P'", Long.class);
        assertThat(compatibility.forDevice(mac)).hasSize(4).allSatisfy(row -> {
            assertThat(row.result().evidence()).isNotEmpty();
            assertThat(row.result().evidence().getFirst().accessedOn()).isEqualTo("2026-12-05");
        });
        var macResponse = http.getForEntity("/api/v1/products/" + mac, ProductResponse.class);
        assertThat(macResponse.getBody().specs()).containsEntry("Bluetooth", "Bluetooth 5.3")
                .containsEntry("Bộ xử lý", "Apple M4 Pro");
    }

    @Test
    void returnsSameProductForIdAndSlug() {
        var byId = http.getForEntity("/api/v1/products/1", ProductResponse.class);
        var bySlug = http.getForEntity("/api/v1/products/by-slug/macbook-pro-14-m4-pro", ProductResponse.class);

        assertThat(byId.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(byId.getBody()).isNotNull().isEqualTo(bySlug.getBody());
        assertThat(byId.getBody().gallery()).isNotEmpty();
        assertThat(byId.getBody().specs()).containsEntry("Bộ xử lý", "Apple M4 Pro");
    }

    @Test
    void sortsAndFiltersInMySqlWithZeroBasedPagination() {
        String query = "/api/v1/products?categoryId=phone&minPrice=28000000&maxPrice=33000000";
        var page = http.getForObject(query + "&size=1&page=1&sort=price,desc&sort=id,asc", ProductPageResponse.class);
        var pastEnd = http.getForObject(query + "&size=1&page=2", ProductPageResponse.class);
        var noMatch = http.getForObject(query + "&keyword=iphone&brand=samsung", ProductPageResponse.class);

        assertThat(page).isNotNull();
        assertThat(page.number()).isEqualTo(1);
        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.content()).extracting(ProductResponse::slug).containsExactly("samsung-galaxy-s25-ultra");
        assertThat(pastEnd.content()).isEmpty();
        assertThat(pastEnd.totalElements()).isEqualTo(2);
        assertThat(noMatch.content()).isEmpty();
        assertThat(noMatch.totalPages()).isZero();
    }
}
