package io.skillgap.backend.account.web.dto;

import io.skillgap.backend.account.domain.UserRole;

public record AdminUserResponse(
        Long id,
        String email,
        String fullName,
        UserRole role,
        Long version,
        Long targetJobId
) {
}
