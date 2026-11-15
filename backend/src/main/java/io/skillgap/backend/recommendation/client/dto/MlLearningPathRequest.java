package io.skillgap.backend.recommendation.client.dto;

import java.util.List;

public record MlLearningPathRequest(
        Long learnerId,
        Long targetJobId,
        List<MlPriorityGap> priorityGaps,
        List<MlResourceCandidate> resourceCandidates,
        int maxRecommendations
) {
}
