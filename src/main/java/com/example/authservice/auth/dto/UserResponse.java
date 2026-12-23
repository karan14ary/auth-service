package com.example.authservice.auth.dto;

import com.example.authservice.user.entity.User;
import java.util.List;

public record UserResponse(Long id, String fullName, String email, String username, List<String> roles) {

    public static UserResponse from(User user) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName())
                .sorted()
                .toList();
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getUsername(), roles);
    }
}
