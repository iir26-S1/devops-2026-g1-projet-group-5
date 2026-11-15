package io.skillgap.backend.recommendation.client.dto;

import java.util.List;

public record MlGapPredictionResponse(
        Long learnerId,
        Long targetJobId,
        double overallReadinessIndex,
        List<MlPriorityGap> priorityGaps
) {
}
