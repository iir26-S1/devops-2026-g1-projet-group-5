package io.skillgap.backend.learningpath.web.dto;

import jakarta.validation.constraints.NotNull;

public record MilestoneCompletionRequest(
        @NotNull Boolean completed
) {
}
