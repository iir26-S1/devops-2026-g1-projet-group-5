package io.skillgap.backend.learningpath.domain;

import io.skillgap.backend.catalog.domain.ResourceAccessType;

public enum MilestoneAccessBadge {
    FREE,
    PAID,
    SUBSCRIPTION;

    public static MilestoneAccessBadge from(ResourceAccessType accessType) {
        return switch (accessType) {
            case SUBSCRIPTION -> SUBSCRIPTION;
            case PAID -> PAID;
            case FREE, OPEN_ACCESS, REGISTRATION_REQUIRED -> FREE;
        };
    }
}
