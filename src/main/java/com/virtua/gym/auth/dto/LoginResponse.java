package com.virtua.gym.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
