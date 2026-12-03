package io.skillgap.backend.dashboard.service;

import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.service.UserProfileService;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.service.AssessmentDiagnosticReportSummary;
import io.skillgap.backend.assessment.service.AssessmentScoringService;
import io.skillgap.backend.assessment.service.AssessmentSessionService;
import io.skillgap.backend.assessment.web.dto.ActiveAssessmentSessionResponse;
import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import io.skillgap.backend.assessment.web.dto.SkillScore;
import io.skillgap.backend.dashboard.domain.DashboardOnboardingState;
import io.skillgap.backend.dashboard.domain.LearningPathAvailability;
import io.skillgap.backend.dashboard.domain.TargetProfessionStatus;
import io.skillgap.backend.dashboard.mapper.LearnerDashboardMapper;
import io.skillgap.backend.dashboard.web.dto.DashboardAssessmentAnalytics;
import io.skillgap.backend.dashboard.web.dto.DashboardAssessmentSummary;
import io.skillgap.backend.dashboard.web.dto.DashboardLearningPathSummary;
import io.skillgap.backend.dashboard.web.dto.LearnerDashboardResponse;
import io.skillgap.backend.framework.service.FrameworkService;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class LearnerDashboardService {

    private static final int RECENT_ASSESSMENTS_LIMIT = 5;

    private final UserProfileService userProfileService;
    private final FrameworkService frameworkService;
    private final AssessmentSessionService assessmentSessionService;
    private final AssessmentScoringService assessmentScoringService;
    private final LearnerDashboardMapper dashboardMapper;

    public LearnerDashboardResponse getDashboard(String subject) {
        UserResponse learner = userProfileService.getCurrentUser(subject);
        if (learner.role() != UserRole.LEARNER) {
            throw new AccessDeniedException("Only learners can access the learner analytics dashboard");
        }

        TargetProfessionResolution targetResolution = resolveTargetProfession(learner.targetJobId());
        ActiveAssessmentSessionResponse activeSession = assessmentSessionService
                .getActiveSession(learner.id())
                .orElse(null);
        DashboardAssessmentAnalytics analytics = resolveAssessmentAnalytics(learner.id());
        DashboardOnboardingState onboardingState = resolveOnboardingState(
                analytics,
                activeSession,
                targetResolution.status()
        );
        DashboardLearningPathSummary learningPath = unavailableLearningPath(analytics != null);

        log.debug(
                "Aggregated learner dashboard for learnerId={} onboardingState={} completedAssessments={}",
                learner.id(),
                onboardingState,
                analytics != null ? analytics.completedAssessmentsCount() : 0
        );

        return new LearnerDashboardResponse(
                learner,
                onboardingState,
                targetResolution.status(),
                targetResolution.job(),
                activeSession,
                analytics,
                learningPath
        );
    }

    private TargetProfessionResolution resolveTargetProfession(Long targetJobId) {
        if (targetJobId == null) {
            return new TargetProfessionResolution(TargetProfessionStatus.NONE, null);
        }
        Optional<JobDetailResponse> activeJob = frameworkService.findActiveJob(targetJobId);
        return activeJob
                .map(job -> new TargetProfessionResolution(TargetProfessionStatus.ACTIVE, job))
                .orElseGet(() -> new TargetProfessionResolution(TargetProfessionStatus.ARCHIVED, null));
    }

    private DashboardAssessmentAnalytics resolveAssessmentAnalytics(Long learnerId) {
        long completedCount = assessmentScoringService.countCompletedReports(learnerId);
        if (completedCount <= 0) {
            return null;
        }

        List<AssessmentDiagnosticReportSummary> recentSummaries =
                assessmentScoringService.findRecentReportSummaries(learnerId, RECENT_ASSESSMENTS_LIMIT);
        if (recentSummaries.isEmpty()) {
            return null;
        }

        AssessmentDiagnosticReportSummary latestSummary = recentSummaries.get(0);
        AssessmentDiagnosticReport latestReport = assessmentScoringService.getReport(
                latestSummary.assessmentId(),
                learnerId
        );
        AssessmentResultResponse latestResult = dashboardMapper.toAssessmentResult(latestReport);

        BigDecimal previousReadinessIndex = assessmentScoringService
                .findPreviousReadinessIndex(
                        learnerId,
                        latestResult.targetJobId(),
                        latestResult.assessmentId()
                )
                .orElse(null);
        BigDecimal readinessDelta = previousReadinessIndex != null
                ? latestResult.overallReadinessIndex()
                        .subtract(previousReadinessIndex)
                        .setScale(4, RoundingMode.HALF_UP)
                : null;

        List<SkillScore> prioritySkills = latestResult.skillScores().stream()
                .filter(score -> score.gap() < 0)
                .toList();
        List<DashboardAssessmentSummary> recentAssessments =
                dashboardMapper.toAssessmentSummaries(recentSummaries);

        return new DashboardAssessmentAnalytics(
                completedCount,
                latestResult,
                previousReadinessIndex,
                readinessDelta,
                prioritySkills,
                recentAssessments
        );
    }

    private DashboardOnboardingState resolveOnboardingState(
            DashboardAssessmentAnalytics analytics,
            ActiveAssessmentSessionResponse activeSession,
            TargetProfessionStatus targetStatus
    ) {
        if (analytics != null) {
            return DashboardOnboardingState.ACTIVE_ANALYTICS;
        }
        if (activeSession != null) {
            return DashboardOnboardingState.RESUME_FIRST_ASSESSMENT;
        }
        if (targetStatus == TargetProfessionStatus.ACTIVE) {
            return DashboardOnboardingState.START_FIRST_ASSESSMENT;
        }
        return DashboardOnboardingState.SELECT_TARGET_PROFESSION;
    }

    private DashboardLearningPathSummary unavailableLearningPath(boolean hasCompletedAssessment) {
        String detail = hasCompletedAssessment
                ? "Active learning modules and next milestones are unavailable until curriculum pathway and progress tracking (US-10 and US-11) are integrated."
                : "Complete an assessment once curriculum pathway and progress tracking (US-10 and US-11) are integrated to unlock active modules and next milestones.";
        return new DashboardLearningPathSummary(
                LearningPathAvailability.UNAVAILABLE,
                detail,
                null,
                0,
                0,
                List.of(),
                List.of()
        );
    }

    private record TargetProfessionResolution(TargetProfessionStatus status, JobDetailResponse job) {
    }
}
