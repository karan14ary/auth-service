package com.example.authservice.common.exception;

import org.springframework.http.HttpStatus;

public class AuthenticationFailedException extends ApiException {
    public AuthenticationFailedException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials");
    }
}
