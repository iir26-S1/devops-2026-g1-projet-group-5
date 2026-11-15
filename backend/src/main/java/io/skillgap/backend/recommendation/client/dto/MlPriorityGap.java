package io.skillgap.backend.recommendation.client.dto;

public record MlPriorityGap(
        Long skillId,
        String skillName,
        int currentLevel,
        int targetLevel,
        int deficit,
        String severity,
        double gapScore
) {
}
