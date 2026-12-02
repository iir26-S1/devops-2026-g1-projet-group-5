package io.skillgap.backend.assessment.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SubmitAssessmentRequest(
        @NotEmpty @Size(max = 24) List<@NotNull @Valid AssessmentAnswerSubmissionRequest> answers
) {
}
