package com.example.authservice.auth.service;

import com.example.authservice.auth.dto.LoginRequest;
import com.example.authservice.auth.dto.RegisterRequest;
import com.example.authservice.auth.dto.TokenResponse;
import com.example.authservice.auth.dto.UserResponse;
import com.example.authservice.auth.security.JwtService;
import com.example.authservice.common.exception.ApiException;
import com.example.authservice.common.exception.AuthenticationFailedException;
import com.example.authservice.common.exception.UserConflictException;
import com.example.authservice.refresh_token.entity.RefreshToken;
import com.example.authservice.refresh_token.repository.RefreshTokenRepository;
import com.example.authservice.role.entity.Role;
import com.example.authservice.role.repository.RoleRepository;
import com.example.authservice.user.entity.User;
import com.example.authservice.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final Duration refreshTokenTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            @Value("${auth.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        if (refreshTokenTtl.isZero() || refreshTokenTtl.isNegative()) {
            throw new IllegalStateException("Refresh token lifetime must be positive");
        }
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        String username = request.username().strip().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new UserConflictException("Email is already registered");
        }
        if (userRepository.existsByUsername(username)) {
            throw new UserConflictException("Username is already taken");
        }

        Role studentRole = roleRepository.findByName("STUDENT")
                .orElseThrow(() -> new IllegalStateException("Required STUDENT role is missing"));
        User user = new User(
                request.fullName().strip(),
                email,
                username,
                passwordEncoder.encode(request.password()),
                studentRole);
        try {
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new UserConflictException("Email or username is already registered");
        }
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        String identifier = request.identifier().strip().toLowerCase(Locale.ROOT);
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new AuthenticationFailedException();
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(identifier, request.password()));
        } catch (AuthenticationServiceException exception) {
            throw exception;
        } catch (AuthenticationException exception) {
            throw new AuthenticationFailedException();
        }

        User user = (User) authentication.getPrincipal();
        return issueTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String rawRefreshToken) {
        Instant now = Instant.now();
        RefreshToken oldToken = refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawRefreshToken))
                .orElseThrow(AuthenticationFailedException::new);
        User user = oldToken.getUser();
        if (oldToken.getRevokedAt() != null
                || !oldToken.getExpiresAt().isAfter(now)
                || !user.isEnabled()
                || !user.isAccountNonLocked()) {
            throw new AuthenticationFailedException();
        }
        oldToken.revoke(now);
        refreshTokenRepository.save(oldToken);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken, String authenticatedUsername) {
        String username = authenticatedUsername.strip().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailOrUsername(username, username)
                .orElseThrow(AuthenticationFailedException::new);
        RefreshToken token = refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawRefreshToken))
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "TOKEN_NOT_OWNED", "Refresh token does not belong to this user"));
        if (!token.getUser().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TOKEN_NOT_OWNED", "Refresh token does not belong to this user");
        }
        token.revoke(Instant.now());
        refreshTokenRepository.save(token);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(String authenticatedUsername) {
        String username = authenticatedUsername.strip().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailOrUsername(username, username)
                .orElseThrow(AuthenticationFailedException::new);
        return UserResponse.from(user);
    }

    private TokenResponse issueTokens(User user) {
        byte[] randomToken = new byte[32];
        secureRandom.nextBytes(randomToken);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);
        Instant now = Instant.now();
        refreshTokenRepository.save(new RefreshToken(
                user, hashToken(rawRefreshToken), now, now.plus(refreshTokenTtl)));
        return new TokenResponse(
                jwtService.issueAccessToken(user),
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                rawRefreshToken,
                UserResponse.from(user));
    }

    private String hashToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
