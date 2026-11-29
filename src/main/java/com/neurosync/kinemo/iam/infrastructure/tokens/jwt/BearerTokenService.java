package com.neurosync.kinemo.iam.infrastructure.tokens.jwt;

import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import com.neurosync.kinemo.iam.infrastructure.persistence.*;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Service
public class BearerTokenService implements TokenService {
    private final SecretKey key;
    private final long seconds;
    private final TokenSessionRepository sessions;
    public BearerTokenService(@Value("${iam.jwt.secret:}") String secret,
            @Value("${iam.jwt.expiration-seconds:3600}") long seconds, Environment environment, TokenSessionRepository sessions) {
        if (secret.isBlank()) {
            if (environment.matchesProfiles("evaluation", "prod")) throw new IllegalStateException("Define IAM_JWT_SECRET before deploying IAM.");
            key = Jwts.SIG.HS256.key().build();
        } else {
            if (secret.getBytes(StandardCharsets.UTF_8).length < 32) throw new IllegalStateException("IAM_JWT_SECRET must contain at least 32 bytes.");
            key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        }
        if (seconds < 60 || seconds > 86400) throw new IllegalStateException("JWT expiry must be between 60 and 86400 seconds.");
        this.seconds = seconds; this.sessions = sessions;
    }
    @Transactional
    public IssuedToken issue(User user) {
        var now = Instant.now(); var expires = now.plusSeconds(seconds); var id = UUID.randomUUID().toString();
        sessions.save(new TokenSession(id, user.getId(), expires));
        var token = Jwts.builder().issuer("kinemo").subject(user.getId().toString()).id(id)
                .issuedAt(Date.from(now)).expiration(Date.from(expires)).signWith(key, Jwts.SIG.HS256).compact();
        return new IssuedToken(token, expires);
    }
    @Transactional(readOnly = true)
    public Optional<Identity> validate(String token) {
        try {
            var claims = Jwts.parser().verifyWith(key).requireIssuer("kinemo").build().parseSignedClaims(token).getPayload();
            var userId = Long.valueOf(claims.getSubject());
            return sessions.findById(claims.getId()).filter(s -> !s.isRevoked() && s.getUserId().equals(userId)
                    && s.getExpiresAt().isAfter(Instant.now())).map(s -> new Identity(userId, s.getId()));
        } catch (JwtException | IllegalArgumentException exception) { return Optional.empty(); }
    }
    @Transactional
    public void revoke(String sessionId) { sessions.findById(sessionId).ifPresent(TokenSession::revoke); }
}
