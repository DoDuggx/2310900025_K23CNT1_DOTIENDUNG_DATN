package vn.novamart.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.entity.Role;
import vn.novamart.repository.UserRepository;

@Component
@Profile("dev")
public class DemoAccountSetup implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private final String customerPassword;

    public DemoAccountSetup(UserRepository users, PasswordEncoder encoder,
                            @Value("${NOVAMART_DEMO_ADMIN_PASSWORD:}") String adminPassword,
                            @Value("${NOVAMART_DEMO_CUSTOMER_PASSWORD:}") String customerPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
        this.customerPassword = customerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        initialize("admin@novamart.example", Role.ADMIN, adminPassword);
        initialize("customer1@novamart.example", Role.CUSTOMER, customerPassword);
    }

    private void initialize(String email, Role role, String password) {
        if (password.isEmpty()) return;
        var user = users.findByEmail(email).filter(account -> account.getRole() == role)
                .orElseThrow(() -> new IllegalStateException("Dev seed account missing or role mismatch."));
        if (user.isEnabled()) return;
        if (password.isBlank() || password.length() < 12) {
            throw new IllegalArgumentException("Demo passwords must contain at least 12 characters.");
        }
        AuthService.validatePassword(password);
        user.enableWithPasswordHash(encoder.encode(password));
    }
}
