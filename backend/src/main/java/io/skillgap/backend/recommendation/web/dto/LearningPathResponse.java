package io.skillgap.backend.recommendation.web.dto;

import java.util.List;

public record LearningPathResponse(
        Long learnerId,
        String recommendationSource,
        String modelStatus,
        String modelVersion,
        List<RecommendedCourseResponse> recommendations
) {
}
