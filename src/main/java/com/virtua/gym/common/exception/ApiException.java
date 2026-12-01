package com.virtua.gym.common.exception;

import org.springframework.http.HttpStatus;

// the message is sent to the client, so no personal data or internals in it
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
