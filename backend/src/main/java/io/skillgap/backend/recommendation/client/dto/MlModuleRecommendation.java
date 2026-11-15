package io.skillgap.backend.recommendation.client.dto;

public record MlModuleRecommendation(
        Long resourceId,
        String title,
        String provider,
        String url,
        String resourceType,
        String difficulty,
        String language,
        String accessType,
        Long targetSkillId,
        String targetSkillName,
        int estimatedHours,
        double relevanceScore,
        double confidenceScore,
        String justification
) {
}
