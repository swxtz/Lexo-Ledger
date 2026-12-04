package com.swxtz.lexoledger.application.service;

import com.swxtz.lexoledger.api.dto.auth.AuthResponse;
import com.swxtz.lexoledger.api.dto.auth.LoginRequest;
import com.swxtz.lexoledger.api.dto.auth.RegisterRequest;
import com.swxtz.lexoledger.domain.entity.User;
import com.swxtz.lexoledger.domain.entity.Wallet;
import com.swxtz.lexoledger.domain.exception.BusinessRuleException;
import com.swxtz.lexoledger.infra.security.JwtService;
import com.swxtz.lexoledger.repository.UserRepository;
import com.swxtz.lexoledger.repository.WalletRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Should register user, provision empty wallet, and return JWT")
    void shouldRegisterUserAndProvisionWallet() {
        RegisterRequest request = new RegisterRequest(
                "Gustavo Mendonça",
                "12345678901",
                "  Gustavo@LexoLedger.io ",
                "StrongPass123"
        );

        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();

        when(userRepository.existsByEmailOrDocument("gustavo@lexoledger.io", "12345678901")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass123")).thenReturn("$2a$10$encodedHash");

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", userId);
            return user;
        });

        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> {
            Wallet wallet = invocation.getArgument(0);
            assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
            ReflectionTestUtils.setField(wallet, "id", walletId);
            return wallet;
        });

        when(jwtService.generateToken(any(User.class), eq(walletId))).thenReturn("mocked.jwt.token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("mocked.jwt.token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.walletId()).isEqualTo(walletId);

        verify(userRepository).save(any(User.class));
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    @DisplayName("Should reject registration when email or document already exists")
    void shouldRejectDuplicateEmailOrDocument() {
        RegisterRequest request = new RegisterRequest(
                "Gustavo Mendonça",
                "12345678901",
                "gustavo@lexoledger.io",
                "StrongPass123"
        );

        when(userRepository.existsByEmailOrDocument("gustavo@lexoledger.io", "12345678901")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Email or document is already registered.");

        verify(userRepository, never()).save(any());
        verify(walletRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should authenticate valid user credentials and issue JWT")
    void shouldLoginSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();

        User user = new User("Gustavo Mendonça", "12345678901", "gustavo@lexoledger.io", "$2a$10$encodedHash");
        ReflectionTestUtils.setField(user, "id", userId);

        Wallet wallet = new Wallet(user);
        ReflectionTestUtils.setField(wallet, "id", walletId);

        when(userRepository.findByEmail("gustavo@lexoledger.io")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("StrongPass123", "$2a$10$encodedHash")).thenReturn(true);
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));
        when(jwtService.generateToken(user, walletId)).thenReturn("login.jwt.token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.login(new LoginRequest("GUSTAVO@lexoledger.io", "StrongPass123"));

        assertThat(response.accessToken()).isEqualTo("login.jwt.token");
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.walletId()).isEqualTo(walletId);
    }

    @Test
    @DisplayName("Should throw BadCredentialsException when password does not match")
    void shouldRejectInvalidPassword() {
        User user = new User("Gustavo Mendonça", "12345678901", "gustavo@lexoledger.io", "$2a$10$encodedHash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());

        when(userRepository.findByEmail("gustavo@lexoledger.io")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword", "$2a$10$encodedHash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("gustavo@lexoledger.io", "WrongPassword")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password.");

        verify(jwtService, never()).generateToken(any(), any());
    }

    @Test
    @DisplayName("Should throw BadCredentialsException when email is not found")
    void shouldRejectUnknownEmail() {
        when(userRepository.findByEmail("unknown@lexoledger.io")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("unknown@lexoledger.io", "StrongPass123")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password.");
    }
}