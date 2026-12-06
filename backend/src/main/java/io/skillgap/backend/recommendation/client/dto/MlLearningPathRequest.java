package io.skillgap.backend.recommendation.client.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record MlLearningPathRequest(
        @NotNull @Positive Integer learnerId,
        @NotEmpty List<@Valid MlPrioritySkillLevel> prioritySkills,
        @NotNull List<@NotBlank String> learnerSkills,
        @NotNull @Min(1) Integer maxRecommendations
) {
}
