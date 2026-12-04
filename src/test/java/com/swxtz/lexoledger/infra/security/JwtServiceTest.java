package com.swxtz.lexoledger.infra.security;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.swxtz.lexoledger.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();

        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        JwtProperties properties = new JwtProperties(privateKey, publicKey, 3600L);

        JWK jwk = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));

        this.jwtDecoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
        this.jwtService = new JwtService(encoder, properties);
    }

    @Test
    @DisplayName("Should generate a signed JWT containing userId, walletId, and email claims")
    void shouldGenerateValidJwtWithExpectedClaims() {
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();

        User user = new User("Gustavo Mendonça", "12345678901", "gustavo@lexoledger.io", "hashed_pw");
        ReflectionTestUtils.setField(user, "id", userId);

        String token = jwtService.generateToken(user, walletId);
        Jwt decoded = jwtDecoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo(userId.toString());
        assertThat(decoded.getClaimAsString("email")).isEqualTo("gustavo@lexoledger.io");
        assertThat(decoded.getClaimAsString("walletId")).isEqualTo(walletId.toString());
        assertThat(decoded.getIssuer().toString()).isEqualTo("https://lexoledger.io");
        assertThat(decoded.getExpiresAt()).isAfter(Instant.now().plusSeconds(3500));
    }
}