package io.skillgap.backend.assessment.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StartAssessmentRequest(
        @NotNull @Positive Long jobId
) {
}
