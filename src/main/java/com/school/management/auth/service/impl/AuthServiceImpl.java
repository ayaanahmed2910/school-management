package com.school.management.auth.service.impl;

import com.school.management.auth.dto.GoogleLoginRequest;
import com.school.management.auth.dto.LoginRequest;
import com.school.management.auth.dto.LoginResponse;
import com.school.management.auth.service.AuthService;
import com.school.management.auth.service.GoogleTokenVerifier;
import com.school.management.auth.service.RefreshTokenService;
import com.school.management.auth.service.RefreshTokenService.NewToken;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final RefreshTokenService refreshTokenService;
    private final GoogleTokenVerifier googleTokenVerifier;

    @Value("${app.jwt.expiry-minutes}")
    private long expiryMinutes;

    @Override
    @Transactional
    public Session login(LoginRequest request) {
        // Same message for "no such email" and "wrong password",
        // so hackers can't find out which emails exist.
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(request.email())
                .filter(UserAccount::isActive)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        return newSession(refreshTokenService.create(user, Boolean.TRUE.equals(request.rememberMe())));
    }

    // Google says who it is. The school still decides who may enter: only emails that have an account.
    @Override
    @Transactional
    public Session loginWithGoogle(GoogleLoginRequest request) {
        String email = googleTokenVerifier.verifiedEmail(request.credential());
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email)
                .filter(UserAccount::isActive)
                .orElseThrow(() -> new BadCredentialsException(
                        "Your school has no account for " + email + ". Please ask your school admin."));
        return newSession(refreshTokenService.create(user, Boolean.TRUE.equals(request.rememberMe())));
    }

    @Override
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public Session refresh(String refreshSecret) {
        return newSession(refreshTokenService.exchange(refreshSecret));
    }

    @Override
    public void logout(String refreshSecret) {
        refreshTokenService.end(refreshSecret);
    }

    private Session newSession(NewToken refresh) {
        return new Session(accessTokenFor(refresh.user()), refresh.secret(), refresh.remember());
    }

    // The token that React sends with every request. It works for 60 minutes.
    private LoginResponse accessTokenFor(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("school-management")
                .issuedAt(now)
                .expiresAt(now.plus(expiryMinutes, ChronoUnit.MINUTES))
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name());
        if (user.getSchool() != null) {
            claims.claim("schoolId", user.getSchool().getId());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build()))
                .getTokenValue();

        return new LoginResponse(token, expiryMinutes * 60, user.getRole().name());
    }
}
