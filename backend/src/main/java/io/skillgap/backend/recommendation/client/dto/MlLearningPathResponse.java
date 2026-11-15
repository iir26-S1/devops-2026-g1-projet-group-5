package io.skillgap.backend.recommendation.client.dto;

import java.time.Instant;
import java.util.List;

public record MlLearningPathResponse(
        Long learnerId,
        Long targetJobId,
        String recommendationSource,
        String modelStatus,
        String modelVersion,
        String modelArtifactFingerprint,
        Instant generatedAt,
        List<MlModuleRecommendation> recommendations
) {
}
