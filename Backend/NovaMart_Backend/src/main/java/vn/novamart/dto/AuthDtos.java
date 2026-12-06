package vn.novamart.dto;

import java.time.Instant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.novamart.entity.Role;
import vn.novamart.entity.User;

public final class AuthDtos {
    private AuthDtos() {}

    public record Register(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {}

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull @Size(min = 1, max = 72) String password
    ) {}

    public record Profile(String id, String fullName, String email, Role role) {
        public static Profile from(User user) {
            return new Profile(user.getId().toString(), user.getFullName(), user.getEmail(), user.getRole());
        }
    }

    public record Session(String accessToken, Instant expiresAt, Profile user) {}
}
