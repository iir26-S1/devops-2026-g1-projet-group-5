package io.skillgap.backend.recommendation.client.dto;

import java.util.List;

public record MlLearningPathResponse(
        Integer learnerId,
        String recommendationSource,
        String modelStatus,
        String modelVersion,
        List<MlCourseRecommendation> recommendations
) {
}
