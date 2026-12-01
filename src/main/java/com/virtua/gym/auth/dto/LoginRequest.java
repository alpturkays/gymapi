package com.virtua.gym.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 128) String password
) {

    // don't leak the password into logs
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
