package io.skillgap.backend.recommendation.web.dto;

public record RecommendedCourseResponse(
        String courseId,
        String title,
        String provider,
        Long targetSkillId,
        Integer estimatedHours,
        String difficulty,
        Double confidenceScore
) {
}
