package com.swxtz.lexoledger.application.service;

import com.swxtz.lexoledger.api.dto.auth.AuthResponse;
import com.swxtz.lexoledger.api.dto.auth.LoginRequest;
import com.swxtz.lexoledger.api.dto.auth.RegisterRequest;
import com.swxtz.lexoledger.domain.entity.User;
import com.swxtz.lexoledger.domain.entity.Wallet;
import com.swxtz.lexoledger.domain.exception.BusinessRuleException;
import com.swxtz.lexoledger.domain.exception.ResourceNotFoundException;
import com.swxtz.lexoledger.infra.security.JwtService;
import com.swxtz.lexoledger.repository.UserRepository;
import com.swxtz.lexoledger.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailOrDocument(normalizedEmail, request.document())) {
            throw new BusinessRuleException("Email or document is already registered.");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(request.fullName().trim(), request.document(), normalizedEmail, passwordHash);
        User savedUser = userRepository.save(user);

        Wallet wallet = new Wallet(savedUser);
        Wallet savedWallet = walletRepository.save(wallet);

        String token = jwtService.generateToken(savedUser, savedWallet.getId());

        log.atInfo()
                .addKeyValue("userId", savedUser.getId())
                .addKeyValue("walletId", savedWallet.getId())
                .log("User registered and initial wallet provisioned");

        return AuthResponse.bearer(
                token,
                jwtService.getExpirationSeconds(),
                savedUser.getId(),
                savedWallet.getId()
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.atWarn()
                    .addKeyValue("userId", user.getId())
                    .log("Failed login attempt due to invalid password");
            throw new BadCredentialsException("Invalid email or password.");
        }

        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for authenticated user."));

        String token = jwtService.generateToken(user, wallet.getId());

        log.atInfo()
                .addKeyValue("userId", user.getId())
                .log("User authenticated successfully");

        return AuthResponse.bearer(
                token,
                jwtService.getExpirationSeconds(),
                user.getId(),
                wallet.getId()
        );
    }
}