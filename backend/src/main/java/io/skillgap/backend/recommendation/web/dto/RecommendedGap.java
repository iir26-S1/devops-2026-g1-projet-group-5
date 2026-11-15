package io.skillgap.backend.recommendation.web.dto;

public record RecommendedGap(
        Long skillId,
        String skillName,
        int currentLevel,
        int targetLevel,
        int deficit,
        String severity
) {
}
