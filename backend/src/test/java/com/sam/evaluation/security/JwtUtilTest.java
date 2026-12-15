package com.sam.evaluation.security;

import com.sam.evaluation.common.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String SECRET = "test-secret-key-that-is-long-enough-for-hs256";

    @Test
    void tokenRoundTripsUserId() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 8);

        String token = jwtUtil.generateToken(5L, "student", Role.STUDENT);

        assertThat(jwtUtil.parseUserId(token)).isEqualTo(5L);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 8);
        String token = jwtUtil.generateToken(5L, "student", Role.STUDENT);

        // Change the first character of the signature (the part after the last dot).
        // The last character is not used: some of its bits are only padding.
        int signatureStart = token.lastIndexOf('.') + 1;
        char first = token.charAt(signatureStart);
        String tampered = token.substring(0, signatureStart) + (first == 'A' ? 'B' : 'A')
                + token.substring(signatureStart + 1);

        assertThatThrownBy(() -> jwtUtil.parseUserId(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = new JwtUtil("another-secret-key-that-is-long-enough-too", 8)
                .generateToken(5L, "student", Role.STUDENT);

        assertThatThrownBy(() -> new JwtUtil(SECRET, 8).parseUserId(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtUtil expiredUtil = new JwtUtil(SECRET, -1);
        String token = expiredUtil.generateToken(5L, "student", Role.STUDENT);

        assertThatThrownBy(() -> expiredUtil.parseUserId(token)).isInstanceOf(JwtException.class);
    }
}
