package io.skillgap.backend.assessment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
record QuestionOption(
    @Column(name = "option_text", nullable = false, length = 1000) String text,
    @Column(name = "is_correct", nullable = false) boolean correct
) {}
