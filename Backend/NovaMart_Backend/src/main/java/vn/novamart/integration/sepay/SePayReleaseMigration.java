package vn.novamart.integration.sepay;

import java.util.Arrays;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationVersion;

/** Runs the isolated SePay V7 release step without starting the web application. */
public final class SePayReleaseMigration {
    private static final MigrationVersion V5 = MigrationVersion.fromVersion("5");
    private static final MigrationVersion V7 = MigrationVersion.fromVersion("7");
    private static final String SCRIPT = "V7__add_sepay_test_payment.sql";
    private static final String MAIN = "jdbc:mysql://127.0.0.1:3306/novamart_db";
    private static final String REHEARSAL = "jdbc:mysql://127.0.0.1:56519/novamart_release_rehearsal";

    private SePayReleaseMigration() {}

    public static void main(String[] args) {
        if (args.length != 1 || !List.of("plan", "apply").contains(args[0])) {
            throw new IllegalArgumentException("Select plan or apply.");
        }
        String url = System.getenv("NOVAMART_RELEASE_DB_URL");
        if (!MAIN.equals(url) && !REHEARSAL.equals(url)) {
            throw new IllegalStateException("Unrecognized NovaMart release database.");
        }
        boolean apply = args[0].equals("apply");
        if (apply && MAIN.equals(url) && !"true".equals(System.getenv("NOVAMART_APPROVED_MAIN_V7"))) {
            throw new IllegalStateException("Applying V7 to the main database requires separate approval.");
        }

        Flyway flyway = Flyway.configure()
                .dataSource(url, System.getenv("NOVAMART_RELEASE_DB_USER"), System.getenv("NOVAMART_RELEASE_DB_PASSWORD"))
                .locations("classpath:db/migration", "classpath:db/dev")
                .target(V7)
                .ignoreMigrationPatterns("*:pending")
                .cleanDisabled(true)
                .load();
        var info = flyway.info();
        MigrationInfo current = info.current();
        if (current == null || !V5.equals(current.getVersion()) || info.applied().length != 5) {
            throw new IllegalStateException("Expected exactly the five baseline migrations ending at V5.");
        }
        flyway.validate();
        MigrationInfo[] pending = info.pending();
        if (pending.length != 1 || !V7.equals(pending[0].getVersion()) || !SCRIPT.equals(pending[0].getScript())
                || Arrays.stream(info.all()).anyMatch(migration -> MigrationVersion.fromVersion("6").equals(migration.getVersion()))) {
            throw new IllegalStateException("Expected only the SePay V7 migration.");
        }
        System.out.println("Flyway V5 validated. Pending migration: " + SCRIPT);
        if (apply) {
            var result = flyway.migrate();
            flyway.validate();
            var after = flyway.info();
            if (result.migrationsExecuted != 1 || !V7.equals(after.current().getVersion()) || after.pending().length != 0) {
                throw new IllegalStateException("V7 migration did not complete as planned.");
            }
            System.out.println("Flyway V7 applied and validated.");
        }
    }
}
