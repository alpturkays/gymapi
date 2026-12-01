package com.virtua.gym.auth.service;

import com.virtua.gym.auth.dto.LoginResponse;
import com.virtua.gym.auth.entity.Role;
import com.virtua.gym.auth.entity.User;
import com.virtua.gym.auth.repository.UserRepository;
import com.virtua.gym.auth.security.JwtProperties;
import com.virtua.gym.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private static final String EMAIL = "member@example.com";
    private static final String PASSWORD = "Password123!";
    private static final String CLIENT_IP = "127.0.0.1";
    private static final Long USER_ID = 1L;

    // low strength keeps the test fast, production uses the default (10)
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final JwtService jwtService = new JwtService(
            new JwtProperties("dGVzdC1zZWNyZXQtdGhhdC1pcy1sb25nLWVub3VnaC0zMmI=", Duration.ofMinutes(15)));
    private final UserRepository userRepository = mock(UserRepository.class);

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);

        User user = User.create(EMAIL, passwordEncoder.encode(PASSWORD), Role.MEMBER);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    @Test
    void shouldReturnTokenForValidCredentials() {
        LoginResponse response = authService.login(" Member@Example.com ", PASSWORD, CLIENT_IP);

        assertEquals("Bearer", response.tokenType());
        assertEquals(USER_ID, jwtService.parseToken(response.accessToken()).id());
    }

    @Test
    void shouldRejectUnknownEmail() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login("nobody@example.com", PASSWORD, CLIENT_IP));
    }

    @Test
    void shouldRejectWrongPassword() {
        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(EMAIL, "wrong-password", CLIENT_IP));
    }
}
