package io.skillgap.backend.assessment.service;

import java.math.BigDecimal;
import java.time.Instant;

public record AssessmentDiagnosticReportSummary(
        Long assessmentId,
        Long targetJobId,
        String targetJobTitle,
        Instant completedAt,
        int questionCount,
        BigDecimal overallScorePercent,
        BigDecimal overallReadinessIndex,
        int criticalGapsCount,
        int moderateGapsCount,
        int metBenchmarksCount
) {
}
