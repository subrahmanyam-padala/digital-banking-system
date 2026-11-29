package com.bankcore.identity.service;

import com.bankcore.customer.service.CustomerProfileService;
import com.bankcore.identity.domain.RefreshToken;
import com.bankcore.identity.domain.Role;
import com.bankcore.identity.domain.User;
import com.bankcore.identity.dto.AuthResponse;
import com.bankcore.identity.dto.LoginRequest;
import com.bankcore.identity.dto.RefreshTokenRequest;
import com.bankcore.identity.dto.RegisterRequest;
import com.bankcore.identity.exception.DuplicateEmailException;
import com.bankcore.identity.exception.InvalidCredentialsException;
import com.bankcore.identity.exception.InvalidTokenException;
import com.bankcore.identity.repository.RefreshTokenRepository;
import com.bankcore.identity.repository.UserRepository;
import com.bankcore.identity.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthenticationService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final CustomerProfileService customerProfileService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshTokenExpirationMs;

    public AuthenticationService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            CustomerProfileService customerProfileService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.customerProfileService = customerProfileService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException("An account with this email already exists");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(
                request.fullName().trim(),
                normalizedEmail,
                request.phone().trim(),
                passwordHash,
                Role.CUSTOMER
        );
        User savedUser = userRepository.save(user);
        customerProfileService.createProfileForUser(savedUser);

        return issueTokens(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        refreshTokenRepository.revokeAllByUser(user);
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken existing = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (existing.isRevoked() || existing.isExpired()) {
            throw new InvalidTokenException("Refresh token is expired or revoked");
        }

        existing.revoke();
        refreshTokenRepository.save(existing);

        return issueTokens(existing.getUser());
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        RefreshToken existing = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        existing.revoke();
        refreshTokenRepository.save(existing);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenValue = UUID.randomUUID().toString();
        Instant refreshExpiry = Instant.now().plusMillis(refreshTokenExpirationMs);

        RefreshToken refreshToken = new RefreshToken(refreshTokenValue, user, refreshExpiry);
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                refreshTokenValue,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
