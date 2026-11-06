package io.skillgap.backend.framework.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record JobSkillLevelRequest(
    @Min(1) @Max(5) int targetLevel
) {
}

