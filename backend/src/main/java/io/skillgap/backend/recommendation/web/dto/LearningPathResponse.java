package io.skillgap.backend.recommendation.web.dto;

import java.time.Instant;
import java.util.List;

public record LearningPathResponse(
        Long targetJobId,
        String recommendationSource,
        String modelStatus,
        String modelVersion,
        double confidenceScore,
        Instant generatedAt,
        double overallReadinessIndex,
        List<RecommendedGap> gaps,
        List<RecommendedModule> recommendations
) {
}