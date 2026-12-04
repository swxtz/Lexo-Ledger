package com.swxtz.lexoledger.api.dto.auth;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UUID userId,
        UUID walletId
) {
    public static AuthResponse bearer(String token, long expiresIn, UUID userId, UUID walletId) {
        return new AuthResponse(token, "Bearer", expiresIn, userId, walletId);
    }
}