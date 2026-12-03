package io.skillgap.backend.dashboard.web.dto;

import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.assessment.web.dto.ActiveAssessmentSessionResponse;
import io.skillgap.backend.dashboard.domain.DashboardOnboardingState;
import io.skillgap.backend.dashboard.domain.TargetProfessionStatus;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;

public record LearnerDashboardResponse(
        UserResponse learner,
        DashboardOnboardingState onboardingState,
        TargetProfessionStatus targetProfessionStatus,
        JobDetailResponse targetProfession,
        ActiveAssessmentSessionResponse activeSession,
        DashboardAssessmentAnalytics assessmentAnalytics,
        DashboardLearningPathSummary learningPath
) {
}
