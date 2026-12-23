package com.example.authservice.common.exception;

import org.springframework.http.HttpStatus;

public class UserConflictException extends ApiException {
    public UserConflictException(String message) {
        super(HttpStatus.CONFLICT, "USER_CONFLICT", message);
    }
}
