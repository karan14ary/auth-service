package com.example.authservice.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank
                @Size(min = 3, max = 32)
                @Pattern(regexp = "[a-zA-Z0-9][a-zA-Z0-9._-]*")
                String username,
        @NotBlank @PasswordPolicy String password) {
}
