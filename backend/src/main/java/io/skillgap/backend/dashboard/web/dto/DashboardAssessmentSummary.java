package io.skillgap.backend.dashboard.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record DashboardAssessmentSummary(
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
