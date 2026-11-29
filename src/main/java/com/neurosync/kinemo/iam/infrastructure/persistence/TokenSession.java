package com.neurosync.kinemo.iam.infrastructure.persistence;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
@Entity @Table(name = "iam_token_sessions", indexes = @Index(name = "ix_iam_session_expiry", columnList = "expires_at")) @Getter
public class TokenSession {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false) private Long userId;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    private boolean revoked;
    protected TokenSession() {}
    public TokenSession(String id, Long userId, Instant expiresAt) { this.id = id; this.userId = userId; this.expiresAt = expiresAt; }
    public void revoke() { revoked = true; }
}
