package io.skillgap.backend.recommendation.client.dto;

public record MlSkillAssessment(
        Long skillId,
        String skillName,
        int currentLevel,
        int targetLevel
) {
}
