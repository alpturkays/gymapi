package com.virtua.gym.auth.security;

import com.virtua.gym.auth.entity.Role;
import com.virtua.gym.auth.entity.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtdGhhdC1pcy1sb25nLWVub3VnaC0zMmI=";
    private static final String OTHER_SECRET = "YW5vdGhlci1zZWNyZXQtdGhhdC1pcy1sb25nLWVub3VnaA==";
    private static final Long USER_ID = 42L;

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(15)));

    @Test
    void shouldParseTokenItGenerated() {
        String token = jwtService.generateToken(member());

        AuthenticatedUser user = jwtService.parseToken(token);

        assertEquals(USER_ID, user.id());
        assertEquals(Role.MEMBER, user.role());
    }

    @Test
    void shouldRejectTokenSignedWithAnotherSecret() {
        JwtService otherService = new JwtService(new JwtProperties(OTHER_SECRET, Duration.ofMinutes(15)));
        String foreignToken = otherService.generateToken(member());

        assertThrows(JwtException.class, () -> jwtService.parseToken(foreignToken));
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtService expiredService = new JwtService(new JwtProperties(SECRET, Duration.ofSeconds(-1)));
        String expiredToken = expiredService.generateToken(member());

        assertThrows(JwtException.class, () -> jwtService.parseToken(expiredToken));
    }

    private static User member() {
        User user = User.create("member@example.com", "hash", Role.MEMBER);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }
}
