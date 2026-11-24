package io.skillgap.backend.account.web.dto;

import java.util.List;

public record AdminAuditLogPageResponse(
        List<AdminAuditLogResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
