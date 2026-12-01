package com.virtua.gym.auth.security;

import com.virtua.gym.common.exception.UnauthorizedException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;

public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER_ATTRIBUTE = "currentUser";

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    public AuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new UnauthorizedException("Missing access token.");
        }

        String token = header.substring(BEARER_PREFIX.length());
        try {
            AuthenticatedUser currentUser = jwtService.parseToken(token);
            request.setAttribute(CURRENT_USER_ATTRIBUTE, currentUser);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            // don't log the token itself
            log.debug("Rejected JWT on {}: {}", request.getRequestURI(), e.getMessage());
            throw new UnauthorizedException("Invalid or expired access token.");
        }
    }
}
