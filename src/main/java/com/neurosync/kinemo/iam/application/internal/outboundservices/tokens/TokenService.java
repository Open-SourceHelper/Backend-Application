package com.neurosync.kinemo.iam.application.internal.outboundservices.tokens;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import java.time.Instant;
import java.util.Optional;
public interface TokenService {
    record IssuedToken(String token, Instant expiresAt) {}
    record Identity(Long userId, String sessionId) {}
    IssuedToken issue(User user);
    Optional<Identity> validate(String token);
    void revoke(String sessionId);
}
