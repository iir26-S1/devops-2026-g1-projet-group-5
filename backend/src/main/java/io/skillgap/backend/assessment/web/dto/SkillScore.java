package io.skillgap.backend.assessment.web.dto;

import io.skillgap.backend.assessment.domain.DiagnosticGapSeverity;

public record SkillScore(
        Long skillId,
        String skillName,
        int currentLevel,
        int targetLevel,
        int gap,
        DiagnosticGapSeverity severity,
        String rationale
) {
}
