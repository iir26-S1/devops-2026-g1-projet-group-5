package io.skillgap.backend.dashboard.web.dto;

import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import io.skillgap.backend.assessment.web.dto.SkillScore;
import java.math.BigDecimal;
import java.util.List;

public record DashboardAssessmentAnalytics(
        long completedAssessmentsCount,
        AssessmentResultResponse latestAssessment,
        BigDecimal previousReadinessIndex,
        BigDecimal readinessDelta,
        List<SkillScore> prioritySkills,
        List<DashboardAssessmentSummary> recentAssessments
) {
}
