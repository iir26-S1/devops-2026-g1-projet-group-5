package io.skillgap.backend.learningpath.web.dto;

import io.skillgap.backend.learningpath.domain.MilestoneAccessBadge;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import java.time.Instant;

public record CurriculumMilestoneResponse(
        Long milestoneId,
        int order,
        Long resourceId,
        String title,
        String provider,
        String resourceUrl,
        MilestoneAccessBadge accessBadge,
        int estimatedHours,
        ResourceDifficulty difficulty,
        Long targetSkillId,
        String targetSkillName,
        Integer observedLevel,
        int targetLevel,
        boolean completed,
        Instant completedAt
) {
}
