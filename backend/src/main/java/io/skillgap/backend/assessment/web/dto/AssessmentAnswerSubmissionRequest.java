package io.skillgap.backend.assessment.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AssessmentAnswerSubmissionRequest(
        @NotNull @Positive Long questionId,
        @NotNull @Size(max = 4) List<@NotNull Integer> selectedOptionIds
) {
}
