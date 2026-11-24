package io.skillgap.backend.recommendation.client.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MlPrioritySkillLevel(
        @NotNull @Min(1) Integer skillId,
        @NotNull @Min(1) @Max(5) Integer currentLevel,
        @NotNull @Min(1) @Max(5) Integer targetLevel
) {
}
