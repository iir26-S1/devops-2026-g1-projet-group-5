package io.skillgap.backend.recommendation.client.dto;

import java.util.List;

public record MlGapPredictionRequest(
        Long learnerId,
        Long targetJobId,
        List<MlSkillAssessment> skillAssessments
) {
}
