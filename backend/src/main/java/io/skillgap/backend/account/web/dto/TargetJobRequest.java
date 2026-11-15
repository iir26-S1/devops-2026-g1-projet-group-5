package io.skillgap.backend.account.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TargetJobRequest(
        @NotNull(message = "Job ID must not be null")
        @Positive(message = "Job ID must be positive")
        Long jobId
) {}

