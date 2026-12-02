package io.skillgap.backend.account.service;

import io.skillgap.backend.account.domain.UserRole;

public record AccountSecurityState(UserRole role, long securityVersion) {
}
