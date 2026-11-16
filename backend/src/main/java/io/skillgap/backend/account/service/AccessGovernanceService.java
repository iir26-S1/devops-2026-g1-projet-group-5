package io.skillgap.backend.account.service;

import io.skillgap.backend.account.domain.AdministrativeAuditLog;
import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.mapper.AccessGovernanceMapper;
import io.skillgap.backend.account.repository.AdministrativeAuditLogRepository;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.account.web.dto.AdminAuditLogPageResponse;
import io.skillgap.backend.account.web.dto.AdminUserPageResponse;
import io.skillgap.backend.account.web.dto.AdminUserResponse;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccessGovernanceService {

    private final UserAccountRepository userAccountRepository;
    private final AdministrativeAuditLogRepository auditLogRepository;
    private final AccessGovernanceMapper mapper;

    @Transactional(readOnly = true)
    public AdminUserPageResponse users(int page, int size, String search, UserRole role) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        Page<UserAccount> users = userAccountRepository.findForAdministration(
                normalizedSearch,
                role,
                PageRequest.of(page, size, Sort.by("fullName").ascending().and(Sort.by("id").ascending()))
        );
        return new AdminUserPageResponse(
                users.map(mapper::toAdminUserResponse).getContent(),
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages(),
                users.isLast()
        );
    }

    @Transactional
    public AdminUserResponse changeRole(Long administratorId, Long targetUserId, UserRole newRole, Long expectedVersion) {
        UserAccount administrator = findUser(administratorId);
        if (administrator.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Administrator role is required");
        }
        if (administratorId.equals(targetUserId)) {
            throw new AccessDeniedException("Administrators cannot change their own role");
        }

        UserAccount target = findUser(targetUserId);
        if (!expectedVersion.equals(target.getVersion())) {
            throw new RoleChangeConflictException("The user was modified by another request. Refresh and try again.");
        }
        if (target.getRole() == newRole) {
            throw new RoleChangeConflictException("The user already has the requested role.");
        }

        UserRole previousRole = target.getRole();
        target.changeRole(newRole);
        auditLogRepository.save(AdministrativeAuditLog.roleChanged(
                administrator,
                target,
                previousRole,
                newRole,
                Instant.now()
        ));
        userAccountRepository.flush();
        auditLogRepository.flush();

        log.info(
                "User role changed administratorId={} targetUserId={} previousRole={} newRole={}",
                administratorId,
                targetUserId,
                previousRole,
                newRole
        );
        return mapper.toAdminUserResponse(target);
    }

    @Transactional(readOnly = true)
    public AdminAuditLogPageResponse auditLogs(int page, int size) {
        Page<AdministrativeAuditLog> logs = auditLogRepository.findAll(
                PageRequest.of(page, size, Sort.by("occurredAt").descending().and(Sort.by("id").descending()))
        );
        return new AdminAuditLogPageResponse(
                logs.map(mapper::toAdminAuditLogResponse).getContent(),
                logs.getNumber(),
                logs.getSize(),
                logs.getTotalElements(),
                logs.getTotalPages(),
                logs.isLast()
        );
    }

    private UserAccount findUser(Long userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User " + userId + " was not found"));
    }
}
