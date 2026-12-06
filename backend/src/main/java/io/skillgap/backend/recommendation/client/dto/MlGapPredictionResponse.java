package io.skillgap.backend.recommendation.client.dto;

import java.util.List;

public record MlGapPredictionResponse(
        Integer learnerId,
        Integer targetJobId,
        Double overallReadinessIndex,
        List<MlPriorityGapItem> priorityGaps
) {
}
