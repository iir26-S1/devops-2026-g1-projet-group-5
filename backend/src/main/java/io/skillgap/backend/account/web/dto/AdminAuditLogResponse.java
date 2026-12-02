package io.skillgap.backend.account.web.dto;

import io.skillgap.backend.account.domain.AdministrativeAction;
import io.skillgap.backend.account.domain.UserRole;
import java.time.Instant;

public record AdminAuditLogResponse(
        Long id,
        AdministrativeAction action,
        Long administratorId,
        String administratorFullName,
        String administratorEmail,
        Long targetUserId,
        String targetUserFullName,
        String targetUserEmail,
        UserRole previousRole,
        UserRole newRole,
        Instant occurredAt
) {
}
