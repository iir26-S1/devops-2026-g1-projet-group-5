package io.skillgap.backend.assessment.web.dto;

import io.skillgap.backend.assessment.domain.AssessmentSessionStatus;
import java.time.Instant;
import java.util.List;

public record AssessmentSessionResponse(
        Long assessmentId,
        Long jobId,
        String targetJobTitle,
        AssessmentSessionStatus status,
        Instant startedAt,
        int questionBudget,
        List<AssessmentQuestionItem> questions
) {
}
