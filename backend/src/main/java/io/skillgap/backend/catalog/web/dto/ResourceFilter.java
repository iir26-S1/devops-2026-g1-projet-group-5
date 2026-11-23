package io.skillgap.backend.catalog.web.dto;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import jakarta.validation.constraints.Size;

public record ResourceFilter(
    @Size(max = 200) String search,
    ResourceType type,
    ResourceDifficulty difficulty,
    Boolean active
) {
}
