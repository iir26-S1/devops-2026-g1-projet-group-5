package io.skillgap.backend.account.web.dto;

import io.skillgap.backend.account.domain.AuthenticatedUserPrincipal;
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
                user.getTargetJobId()
        );
    }

    public static UserResponse from(AuthenticatedUserPrincipal principal) {
        return new UserResponse(
                principal.id(),
                principal.email(),
                principal.fullName(),
                principal.role(),
                principal.targetJobId()
        );
    }
}
