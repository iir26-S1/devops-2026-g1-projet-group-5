package io.skillgap.backend.account.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "administrative_audit_logs",
        indexes = @Index(name = "idx_admin_audit_logs_occurred_at_id", columnList = "occurred_at DESC, id DESC")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdministrativeAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 50)
    private AdministrativeAction action;

    @Column(name = "administrator_id", nullable = false)
    private Long administratorId;

    @Column(name = "administrator_full_name", nullable = false, length = 120)
    private String administratorFullName;

    @Column(name = "administrator_email", nullable = false, length = 320)
    private String administratorEmail;

    @Column(name = "target_user_id", nullable = false)
    private Long targetUserId;

    @Column(name = "target_user_full_name", nullable = false, length = 120)
    private String targetUserFullName;

    @Column(name = "target_user_email", nullable = false, length = 320)
    private String targetUserEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_role", nullable = false, length = 20)
    private UserRole previousRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_role", nullable = false, length = 20)
    private UserRole newRole;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    public static AdministrativeAuditLog roleChanged(
            UserAccount administrator,
            UserAccount target,
            UserRole previousRole,
            UserRole newRole,
            Instant occurredAt
    ) {
        AdministrativeAuditLog log = new AdministrativeAuditLog();
        log.action = AdministrativeAction.USER_ROLE_CHANGED;
        log.administratorId = administrator.getId();
        log.administratorFullName = administrator.getFullName();
        log.administratorEmail = administrator.getEmail();
        log.targetUserId = target.getId();
        log.targetUserFullName = target.getFullName();
        log.targetUserEmail = target.getEmail();
        log.previousRole = previousRole;
        log.newRole = newRole;
        log.occurredAt = occurredAt;
        return log;
    }
}
