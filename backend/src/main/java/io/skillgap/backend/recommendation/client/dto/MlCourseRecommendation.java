package io.skillgap.backend.recommendation.client.dto;

public record MlCourseRecommendation(
        String courseId,
        String title,
        String provider,
        Integer targetSkillId,
        Integer estimatedHours,
        String difficulty,
        Double confidenceScore
) {
}
