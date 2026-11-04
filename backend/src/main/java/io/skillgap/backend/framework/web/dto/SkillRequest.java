package io.skillgap.backend.framework.web.dto;

import jakarta.validation.constraints.NotBlank;

public record SkillRequest(
    @NotBlank String name,
    @NotBlank String category,
    String description
) {
}
