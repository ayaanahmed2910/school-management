package com.school.management.auth.entity;

import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// One "stay logged in" token. We never save the token itself, only its hash.
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "login_id", nullable = false, length = 36)
    private String loginId;

    @Column(name = "remember", nullable = false)
    private boolean remember;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Setter
    @Column(name = "used_at")
    private Instant usedAt;

    @Builder
    public RefreshToken(UserAccount user, String tokenHash, String loginId, boolean remember, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.loginId = loginId;
        this.remember = remember;
        this.expiresAt = expiresAt;
    }
}
