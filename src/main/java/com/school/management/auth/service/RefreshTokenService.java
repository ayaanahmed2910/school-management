package com.school.management.auth.service;

import com.school.management.auth.entity.RefreshToken;
import com.school.management.auth.repository.RefreshTokenRepository;
import com.school.management.user.entity.UserAccount;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

// Makes, changes and ends the "stay logged in" tokens
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RefreshTokenService {

    public static final Duration REMEMBER = Duration.ofDays(7);     // "Keep me logged in"
    private static final Duration SHORT = Duration.ofHours(12);     // without it: one working day
    private static final Duration TWO_TABS = Duration.ofSeconds(30);
    private static final SecureRandom RANDOM = new SecureRandom();

    // secret = goes into the cookie and is never saved
    public record NewToken(String secret, UserAccount user, boolean remember) {
    }

    private final RefreshTokenRepository refreshTokenRepository;

    public NewToken create(UserAccount user, boolean remember) {
        return create(user, remember, UUID.randomUUID().toString());
    }

    private NewToken create(UserAccount user, boolean remember, String loginId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokenRepository.save(RefreshToken.builder().user(user).tokenHash(hash(secret)).loginId(loginId)
                .remember(remember).expiresAt(Instant.now().plus(remember ? REMEMBER : SHORT)).build());
        return new NewToken(secret, user, remember);
    }

    // The old token is used up and a new one is made.
    // noRollbackFor: when a stolen token is found, ending the login must be saved although we answer 401.
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public NewToken exchange(String secret) {
        Instant now = Instant.now();
        RefreshToken old = refreshTokenRepository.findByTokenHash(hash(secret))
                .filter(t -> t.getExpiresAt().isAfter(now))
                .orElseThrow(RefreshTokenService::ended);
        // A used token comes back later: somebody copied it. End this login for everybody.
        // (Within 30 seconds it is only a second browser tab.)
        boolean copied = old.getUsedAt() != null && old.getUsedAt().plus(TWO_TABS).isBefore(now);
        if (copied || !old.getUser().isActive()) {
            log.warn("Login {} was ended, reason: {}", old.getLoginId(), copied ? "token used twice" : "account is off");
            refreshTokenRepository.deleteLogin(old.getLoginId());
            throw ended();
        }
        if (old.getUsedAt() == null) {
            old.setUsedAt(now);
        }
        return create(old.getUser(), old.isRemember(), old.getLoginId());
    }

    public void end(String secret) {
        refreshTokenRepository.findByTokenHash(hash(secret))
                .ifPresent(t -> refreshTokenRepository.deleteLogin(t.getLoginId()));
    }

    @Scheduled(cron = "0 0 3 * * *")          // every night at 3
    public void cleanUp() {
        refreshTokenRepository.deleteExpired(Instant.now());
    }

    private static BadCredentialsException ended() {
        return new BadCredentialsException("Your session has ended. Please log in again.");
    }

    private static String hash(String secret) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);     // every Java has SHA-256
        }
    }
}
