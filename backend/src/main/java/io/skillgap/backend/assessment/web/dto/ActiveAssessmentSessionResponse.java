package io.skillgap.backend.assessment.web.dto;

import java.time.Instant;

public record ActiveAssessmentSessionResponse(
        Long assessmentId,
        Long jobId,
        String targetJobTitle,
        Instant startedAt,
        int questionBudget,
        int answeredQuestionCount
) {
}
