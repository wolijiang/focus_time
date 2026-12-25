package com.focustime.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "test-secret-key-0123456789-0123456789-abcdef";

    @Test
    void createAndParseRoundTrip() {
        JwtUtil jwt = new JwtUtil(SECRET, 30);
        String token = jwt.create(42L);
        assertEquals(42L, jwt.parse(token));
        assertEquals(1800, jwt.getTtlSeconds());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtUtil jwt = new JwtUtil(SECRET, -1); // 生成即过期
        String token = jwt.create(1L);
        assertThrows(JwtException.class, () -> jwt.parse(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtUtil jwt = new JwtUtil(SECRET, 30);
        String token = jwt.create(1L);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(JwtException.class, () -> jwt.parse(tampered));
    }

    @Test
    void tokenSignedWithOtherKeyIsRejected() {
        JwtUtil issuer = new JwtUtil(SECRET, 30);
        JwtUtil verifier = new JwtUtil("another-secret-key-0123456789-0123456789", 30);
        String token = issuer.create(1L);
        assertThrows(JwtException.class, () -> verifier.parse(token));
    }

    @Test
    void weakSecretFailsFast() {
        assertThrows(Exception.class, () -> new JwtUtil("short", 30));
    }
}