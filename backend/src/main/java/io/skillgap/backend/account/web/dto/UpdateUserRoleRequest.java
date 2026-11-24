package io.skillgap.backend.account.web.dto;

import io.skillgap.backend.account.domain.UserRole;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateUserRoleRequest(
        @NotNull(message = "Role is required") UserRole role,
        @NotNull(message = "Expected version is required")
        @PositiveOrZero(message = "Expected version must not be negative") Long expectedVersion
) {
}
