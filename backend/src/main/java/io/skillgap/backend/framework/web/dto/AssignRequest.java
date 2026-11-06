package io.skillgap.backend.framework.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AssignRequest(
    @NotNull Long skillId,
    @Min(1) @Max(5) int targetLevel
) {
}
