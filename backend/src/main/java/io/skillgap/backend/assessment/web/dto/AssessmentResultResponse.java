package io.skillgap.backend.assessment.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AssessmentResultResponse(
        Long assessmentId,
        Long targetJobId,
        String targetJobTitle,
        Instant completedAt,
        int questionCount,
        BigDecimal overallScorePercent,
        BigDecimal overallReadinessIndex,
        int atTargetCount,
        int criticalGapsCount,
        int moderateGapsCount,
        int metBenchmarksCount,
        DiagnosticProvenance provenance,
        List<SkillScore> skillScores
) {
}
