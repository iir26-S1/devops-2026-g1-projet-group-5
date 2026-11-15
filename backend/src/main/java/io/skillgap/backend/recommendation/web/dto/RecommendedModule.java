package io.skillgap.backend.recommendation.web.dto;

import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;

public record RecommendedModule(
        Long resourceId,
        String title,
        String provider,
        String url,
        ResourceType resourceType,
        ResourceDifficulty difficulty,
        String language,
        ResourceAccessType accessType,
        Long targetSkillId,
        String targetSkillName,
        int estimatedHours,
        String gapSeverity,
        double relevanceScore,
        double confidenceScore,
        String justification
) {
}
