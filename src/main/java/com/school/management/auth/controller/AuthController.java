package com.school.management.auth.controller;

import com.school.management.auth.dto.AuthSettingsResponse;
import com.school.management.auth.dto.GoogleLoginRequest;
import com.school.management.auth.dto.LoginRequest;
import com.school.management.auth.dto.LoginResponse;
import com.school.management.auth.service.AuthService;
import com.school.management.auth.service.AuthService.Session;
import com.school.management.auth.service.GoogleTokenVerifier;
import com.school.management.auth.service.RefreshTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String COOKIE = "eduvanta_refresh";

    private final AuthService authService;
    private final GoogleTokenVerifier googleTokenVerifier;

    @Value("${app.auth.cookie-secure}")
    private boolean cookieSecure;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return answer(authService.login(request));
    }

    @GetMapping("/settings")
    public ResponseEntity<AuthSettingsResponse> settings() {
        return ResponseEntity.ok(new AuthSettingsResponse(googleTokenVerifier.getClientId()));
    }

    @PostMapping("/google")
    public ResponseEntity<LoginResponse> google(@Valid @RequestBody GoogleLoginRequest request) {
        return answer(authService.loginWithGoogle(request));
    }

    // the token of 60 minutes is over: the cookie gives a new one, without the password
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@CookieValue(name = COOKIE, required = false) String secret) {
        if (secret == null) {
            throw new BadCredentialsException("Your session has ended. Please log in again.");
        }
        return answer(authService.refresh(secret));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE, required = false) String secret) {
        if (secret != null) {
            authService.logout(secret);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
    }

    private ResponseEntity<LoginResponse> answer(Session session) {
        // -1 = the browser forgets the cookie when it is closed
        Duration age = session.remember() ? RefreshTokenService.REMEMBER : Duration.ofSeconds(-1);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshSecret(), age).toString())
                .body(session.body());
    }

    // httpOnly: JavaScript can't read it. SameSite=Strict: other websites can't use it.
    private ResponseCookie cookie(String value, Duration age) {
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(cookieSecure)
                .sameSite("Strict").path("/api/auth").maxAge(age).build();
    }
}
