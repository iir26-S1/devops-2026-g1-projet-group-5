package io.skillgap.backend.dashboard.web.dto;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;

public record DashboardLearningModule(
        String moduleId,
        String title,
        Long skillId,
        String skillName,
        String provider,
        ResourceDifficulty difficulty,
        boolean completed
) {
}
