package io.skillgap.backend.framework.web.dto;

import jakarta.validation.constraints.NotBlank;

public record JobRequest(
    @NotBlank String title,
    String description,
    @NotBlank String category
) {
}
