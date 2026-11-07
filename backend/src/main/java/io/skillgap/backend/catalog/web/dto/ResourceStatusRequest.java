package io.skillgap.backend.catalog.web.dto;

import jakarta.validation.constraints.NotNull;

public record ResourceStatusRequest(
    @NotNull Boolean active
) {
}
