package com.virtua.gym.auth.service;

import com.virtua.gym.auth.dto.LoginResponse;
import com.virtua.gym.auth.entity.User;
import com.virtua.gym.auth.repository.UserRepository;
import com.virtua.gym.auth.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(String email, String rawPassword, String clientIp) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> {
                    // email is personal data, not logged
                    log.warn("Login failed: unknown email, clientIp={}", clientIp);
                    return new InvalidCredentialsException();
                });

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            log.warn("Login failed: wrong password for userId={}, clientIp={}", user.getId(), clientIp);
            throw new InvalidCredentialsException();
        }

        log.info("Login succeeded for userId={}", user.getId());
        String token = jwtService.generateToken(user);
        return new LoginResponse(token, "Bearer", jwtService.getExpiration().toSeconds());
    }
}
