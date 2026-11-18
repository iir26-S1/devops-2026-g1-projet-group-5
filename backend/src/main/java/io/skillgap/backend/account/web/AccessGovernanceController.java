package io.skillgap.backend.account.web;

import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.service.AccessGovernanceService;
import io.skillgap.backend.account.web.dto.AdminAuditLogPageResponse;
import io.skillgap.backend.account.web.dto.AdminUserPageResponse;
import io.skillgap.backend.account.web.dto.AdminUserResponse;
import io.skillgap.backend.account.web.dto.UpdateUserRoleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Validated
public class AccessGovernanceController {

    private final AccessGovernanceService service;

    @GetMapping("/users")
    public AdminUserPageResponse users(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 120, message = "Search query must not exceed 120 characters") String search,
            @RequestParam(required = false) UserRole role
    ) {
        return service.users(page, size, search, role);
    }

    @PutMapping("/users/{id}/role")
    public AdminUserResponse changeRole(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return service.changeRole(Long.valueOf(jwt.getSubject()), id, request.role(), request.expectedVersion());
    }

    @GetMapping("/audit-logs")
    public AdminAuditLogPageResponse auditLogs(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.auditLogs(page, size);
    }
}
