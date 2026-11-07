package io.skillgap.backend.catalog.web.dto;

import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import java.time.LocalDate;
import java.util.List;

public record ResourceResponse(
    Long id,
    String title,
    String url,
    String provider,
    String description,
    ResourceType type,
    ResourceDifficulty difficulty,
    String language,
    ResourceAccessType accessType,
    int estimatedHours,
    boolean active,
    LocalDate verificationDate,
    List<ResourceSkill> skills
) {
}
