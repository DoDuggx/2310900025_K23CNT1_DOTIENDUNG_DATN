package vn.novamart.integration.sepay;

import java.net.URI;
import java.sql.SQLException;
import org.flywaydb.core.api.MigrationVersion;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class SePayFlywayGuard {
    @Bean
    FlywayMigrationStrategy sePayMigrationStrategy() {
        return flyway -> {
            var current = flyway.info().current();
            if (current == null || current.getVersion() == null
                    || current.getVersion().compareTo(MigrationVersion.fromVersion("7")) < 0) {
                try (var connection = flyway.getConfiguration().getDataSource().getConnection()) {
                    String schema = connection.getCatalog();
                    URI url = URI.create(connection.getMetaData().getURL().substring("jdbc:".length()));
                    if (schema == null || !schema.matches("novamart_(?:week8_sepay|test_sepay)")
                            || !"mysql".equals(url.getScheme()) || !"127.0.0.1".equals(url.getHost()) || url.getPort() != 56519) {
                        throw new IllegalStateException("The SePay QA migration requires the isolated MySQL target.");
                    }
                } catch (SQLException failure) {
                    throw new IllegalStateException("Cannot verify the SePay QA MySQL target.", failure);
                }
            }
            flyway.migrate();
        };
    }
}
