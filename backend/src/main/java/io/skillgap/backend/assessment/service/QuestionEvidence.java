package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.MasteryLevel;

public record QuestionEvidence(
        int difficulty,
        boolean correct,
        String diagnosticEvidence
) {
    public QuestionEvidence {
        MasteryLevel.fromValue(difficulty);
        if (diagnosticEvidence == null || diagnosticEvidence.isBlank()) {
            throw new IllegalArgumentException("Question diagnostic evidence is required");
        }
    }
}
