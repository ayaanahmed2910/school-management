package com.school.management.auth.service;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

// Checks the token that Google gives to the browser: is it really signed by Google, and made for OUR app?
@Component
public class GoogleTokenVerifier {

    private static final Set<String> GOOGLE = Set.of("https://accounts.google.com", "accounts.google.com");

    @Getter
    private final String clientId;            // empty = Google login is switched off
    private final NimbusJwtDecoder decoder;

    public GoogleTokenVerifier(@Value("${app.google.client-id}") String clientId,
                               @Value("${app.google.keys-url}") String keysUrl) {
        this.clientId = clientId.trim();
        this.decoder = NimbusJwtDecoder.withJwkSetUri(keysUrl).build();
        this.decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(List.<OAuth2TokenValidator<Jwt>>of(
                new JwtTimestampValidator(),
                new JwtClaimValidator<Object>("iss", iss -> iss != null && GOOGLE.contains(iss.toString())),
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(this.clientId)))));
    }

    // The answer is the email address that Google has checked
    public String verifiedEmail(String googleToken) {
        if (clientId.isEmpty()) {
            throw new BadCredentialsException("Google login is not set up yet");
        }
        Jwt token;
        try {
            token = decoder.decode(googleToken);
        } catch (JwtException ex) {
            throw new BadCredentialsException("Google login did not work. Please try again.", ex);
        }
        if (!Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))) {
            throw new BadCredentialsException("Google has not verified this email address");
        }
        return token.getClaimAsString("email");
    }
}
