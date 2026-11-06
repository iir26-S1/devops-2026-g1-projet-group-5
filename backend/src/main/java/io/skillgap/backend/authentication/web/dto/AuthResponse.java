package io.skillgap.backend.authentication.web.dto;

import io.skillgap.backend.account.web.dto.UserResponse;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserResponse user
) {
}
