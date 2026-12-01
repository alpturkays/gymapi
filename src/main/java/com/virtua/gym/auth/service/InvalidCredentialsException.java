package com.virtua.gym.auth.service;

import com.virtua.gym.common.exception.ApiException;
import org.springframework.http.HttpStatus;

// same message for unknown email and wrong password, so registered emails can't be discovered
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }
}
