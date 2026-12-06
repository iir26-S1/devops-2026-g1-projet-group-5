package io.skillgap.backend.recommendation.client.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MlSkillInput(
        @NotNull @Min(1) Integer skillId,
        String skillName,
        @NotNull @Min(0) @Max(100) Double currentScore,
        @NotNull @Min(0) @Max(100) Double requiredScore
) {
}
