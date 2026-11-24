package io.skillgap.backend.account.repository;

import io.skillgap.backend.account.domain.AdministrativeAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministrativeAuditLogRepository extends JpaRepository<AdministrativeAuditLog, Long> {
}
