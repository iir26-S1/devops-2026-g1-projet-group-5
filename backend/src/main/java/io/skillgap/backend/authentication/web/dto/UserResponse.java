package io.skillgap.backend.authentication.web.dto;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        UserRole role,
        Long targetJobId
) {
    public static UserResponse from(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                null
        );
    }
}
