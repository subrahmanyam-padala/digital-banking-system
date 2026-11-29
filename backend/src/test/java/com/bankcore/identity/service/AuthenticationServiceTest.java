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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private CustomerProfileService customerProfileService;

    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authenticationService = new AuthenticationService(
                userRepository,
                refreshTokenRepository,
                customerProfileService,
                passwordEncoder,
                jwtService,
                604800000L
        );
    }

    @Test
    void register_validRequest_normalizesEmailHashesPasswordAndReturnsTokens() {
        RegisterRequest request = new RegisterRequest(
                "Alice Johnson",
                "  Alice.Johnson@Example.COM ",
                "+14155552671",
                "StrongPass123!"
        );

        when(userRepository.existsByEmail("alice.johnson@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-jwt");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        AuthResponse response = authenticationService.register(request);

        assertEquals("access-jwt", response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("alice.johnson@example.com", response.email());
        assertEquals(Role.CUSTOMER, response.role());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertNotEquals("StrongPass123!", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("StrongPass123!", saved.getPasswordHash()));
    }

    @Test
    void register_duplicateEmail_throwsDuplicateEmailException() {
        RegisterRequest request = new RegisterRequest(
                "Alice Johnson",
                "alice@example.com",
                "+14155552671",
                "StrongPass123!"
        );
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> authenticationService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentialsException() {
        User user = new User(
                "Alice",
                "alice@example.com",
                "+14155552671",
                passwordEncoder.encode("CorrectPass123!"),
                Role.CUSTOMER
        );
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest("alice@example.com", "WrongPass!");

        assertThrows(InvalidCredentialsException.class, () -> authenticationService.login(request));
    }

    @Test
    void refresh_expiredToken_throwsInvalidTokenException() {
        User user = new User("Alice", "alice@example.com", "+14155552671", "hash", Role.CUSTOMER);
        RefreshToken expired = new RefreshToken("expired-token", user, Instant.now().minusSeconds(60));
        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expired));

        assertThrows(InvalidTokenException.class,
                () -> authenticationService.refresh(new RefreshTokenRequest("expired-token")));
    }
}
