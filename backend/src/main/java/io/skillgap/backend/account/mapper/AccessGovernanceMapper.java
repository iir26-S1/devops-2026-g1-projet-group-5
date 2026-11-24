package io.skillgap.backend.account.mapper;

import io.skillgap.backend.account.domain.AdministrativeAuditLog;
import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.web.dto.AdminAuditLogResponse;
import io.skillgap.backend.account.web.dto.AdminUserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccessGovernanceMapper {

    @Mapping(target = "targetJobId", expression = "java(user.getTargetJobId())")
    AdminUserResponse toAdminUserResponse(UserAccount user);

    AdminAuditLogResponse toAdminAuditLogResponse(AdministrativeAuditLog auditLog);
}
