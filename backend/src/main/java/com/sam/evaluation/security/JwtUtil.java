package com.sam.evaluation.security;

import com.sam.evaluation.common.Role;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and checks the JSON Web Tokens used for login. Tokens are signed with HMAC-SHA256 and
 * carry the user id as the subject, plus the username and role for convenience.
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final Duration validity;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration-hours}") long expirationHours) {
        // HS256 needs a key of at least 256 bits (32 bytes); Keys.hmacShaKeyFor rejects shorter ones.
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.validity = Duration.ofHours(expirationHours);
    }

    /** Creates a signed token for the user that expires after the configured number of hours. */
    public String generateToken(Long userId, String username, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(validity)))
                .signWith(key)
                .compact();
    }

    /**
     * Verifies the signature and expiry of a token and returns the user id inside it.
     *
     * @throws JwtException if the token is malformed, tampered with or expired
     */
    public Long parseUserId(String token) {
        String subject = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
        return Long.valueOf(subject);
    }
}
