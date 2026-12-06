package vn.novamart.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import vn.novamart.dto.AuthDtos;
import vn.novamart.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthDtos.Profile register(@Valid @RequestBody AuthDtos.Register input) {
        return auth.register(input);
    }

    @PostMapping("/login")
    ResponseEntity<AuthDtos.Session> login(@Valid @RequestBody AuthDtos.Login input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.login(input));
    }

    @GetMapping("/me")
    AuthDtos.Profile me(@AuthenticationPrincipal Jwt jwt) {
        return auth.profile(Long.parseLong(jwt.getSubject()));
    }
}
