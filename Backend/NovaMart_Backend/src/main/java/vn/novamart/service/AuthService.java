package vn.novamart.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.AuthDtos;
import vn.novamart.entity.User;
import vn.novamart.exception.ApiException;
import vn.novamart.repository.UserRepository;
import vn.novamart.security.JwtConfig;

@Service
public class AuthService {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;
    private final String missingAccountHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder jwtEncoder) {
        this.users = users;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
        this.missingAccountHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AuthDtos.Profile register(AuthDtos.Register input) {
        validatePassword(input.password());
        String email = normalizeEmail(input.email());
        if (users.existsByEmail(email)) throw duplicateEmail();
        try {
            var user = User.customer(input.fullName().strip(), email, passwords.encode(input.password()));
            return AuthDtos.Profile.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            if (ApiException.hasConstraint(ex, "uq_users_email")) throw duplicateEmail();
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public AuthDtos.Session login(AuthDtos.Login input) {
        validatePassword(input.password());
        var user = users.findByEmail(normalizeEmail(input.email())).orElse(null);
        boolean matches = passwords.matches(input.password(), user == null ? missingAccountHash : user.getPasswordHash());
        if (user == null || !matches || !user.isEnabled()) {
            throw ApiException.unauthorized("Email hoặc mật khẩu không đúng.");
        }
        var now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        var expiresAt = now.plus(TOKEN_LIFETIME);
        var claims = JwtClaimsSet.builder().issuer(JwtConfig.ISSUER).audience(List.of(JwtConfig.AUDIENCE))
                .subject(user.getId().toString()).issuedAt(now).expiresAt(expiresAt)
                .id(UUID.randomUUID().toString()).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new AuthDtos.Session(jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(),
                expiresAt, AuthDtos.Profile.from(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.Profile profile(long id) {
        return users.findByIdAndEnabledTrue(id).map(AuthDtos.Profile::from)
                .orElseThrow(() -> ApiException.unauthorized("Phiên đăng nhập đã hết hạn."));
    }

    private static String normalizeEmail(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    static void validatePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.invalid("password", "Mật khẩu không được vượt quá 72 byte UTF-8.");
        }
    }

    private static ApiException duplicateEmail() {
        return ApiException.conflict("email", "Email này đã được đăng ký.");
    }
}
