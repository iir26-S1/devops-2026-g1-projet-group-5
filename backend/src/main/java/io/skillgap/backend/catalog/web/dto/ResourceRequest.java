package io.skillgap.backend.catalog.web.dto;

import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ResourceRequest(
    @NotBlank @Size(max = 200) String title,
    @NotBlank @Size(max = 2048) String url,
    @NotBlank @Size(max = 120) String provider,
    @Size(max = 1000) String description,
    @NotNull ResourceType type,
    @NotNull ResourceDifficulty difficulty,
    @NotBlank @Size(min = 2, max = 8) String language,
    @NotNull ResourceAccessType accessType,
    @Min(1) @Max(1000) int estimatedHours,
    @NotNull @Size(min = 1) List<Long> targetSkillIds
) {
}
