package io.skillgap.backend.recommendation.client.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record MlGapPredictionRequest(
        @NotNull Integer learnerId,
        @NotNull Integer targetJobId,
        @NotEmpty List<@Valid MlSkillInput> skillAssessments
) {
}
