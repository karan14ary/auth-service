package com.example.authservice.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.authservice.auth.dto.RegisterRequest;
import com.example.authservice.auth.security.JwtService;
import com.example.authservice.common.exception.AuthenticationFailedException;
import com.example.authservice.common.exception.UserConflictException;
import com.example.authservice.refresh_token.repository.RefreshTokenRepository;
import com.example.authservice.role.entity.Role;
import com.example.authservice.role.repository.RoleRepository;
import com.example.authservice.user.entity.User;
import com.example.authservice.user.repository.UserRepository;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private UserRepository users;
    private RoleRepository roles;
    private PasswordEncoder passwordEncoder;
    private AuthenticationManager authenticationManager;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        users = org.mockito.Mockito.mock(UserRepository.class);
        roles = org.mockito.Mockito.mock(RoleRepository.class);
        RefreshTokenRepository refreshTokens = org.mockito.Mockito.mock(RefreshTokenRepository.class);
        passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        authenticationManager = org.mockito.Mockito.mock(AuthenticationManager.class);
        JwtService jwtService = new JwtService(
                java.util.Base64.getEncoder().encodeToString(new byte[32]),
                "test-issuer",
                Duration.ofMinutes(15));
        authService = new AuthService(
                users, roles, refreshTokens, passwordEncoder, authenticationManager, jwtService, Duration.ofDays(30));
    }

    @Test
    void registerNormalizesIdentityHashesPasswordAndAssignsStudentRole() {
        Role student = new Role("STUDENT");
        when(users.existsByEmail("alex@example.com")).thenReturn(false);
        when(users.existsByUsername("alex.student")).thenReturn(false);
        when(roles.findByName("STUDENT")).thenReturn(Optional.of(student));
        when(passwordEncoder.encode("Long!Passphrase42")).thenReturn("$2a$test-hash");
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = authService.register(new RegisterRequest(
                "Alex Student", "  Alex@Example.com ", " Alex.Student ", "Long!Passphrase42"));

        assertEquals("alex@example.com", response.email());
        assertEquals("alex.student", response.username());
        assertEquals(java.util.List.of("STUDENT"), response.roles());
        verify(users).saveAndFlush(any(User.class));
        verify(passwordEncoder).encode("Long!Passphrase42");
    }

    @Test
    void duplicateEmailIsRejectedBeforePersisting() {
        when(users.existsByEmail("alex@example.com")).thenReturn(true);

        assertThrows(UserConflictException.class, () -> authService.register(new RegisterRequest(
                "Alex Student", "alex@example.com", "alex.student", "Long!Passphrase42")));

        verify(users, never()).saveAndFlush(any(User.class));
    }

    @Test
    void duplicateUsernameIsRejectedBeforePersisting() {
        when(users.existsByEmail("alex@example.com")).thenReturn(false);
        when(users.existsByUsername("alex.student")).thenReturn(true);

        assertThrows(UserConflictException.class, () -> authService.register(new RegisterRequest(
                "Alex Student", "alex@example.com", "alex.student", "Long!Passphrase42")));

        verify(users, never()).saveAndFlush(any(User.class));
    }

    @Test
    void invalidPasswordReturnsGenericAuthenticationFailure() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("password was incorrect"));

        assertThrows(AuthenticationFailedException.class, () -> authService.login(
                new com.example.authservice.auth.dto.LoginRequest("unknown@example.com", "Long!Passphrase42")));
    }
}
