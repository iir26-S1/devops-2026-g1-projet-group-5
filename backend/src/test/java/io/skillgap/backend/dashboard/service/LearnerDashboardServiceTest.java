package io.skillgap.backend.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.service.UserProfileService;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.DiagnosticGapSeverity;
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
import io.skillgap.backend.dashboard.web.dto.LearnerDashboardResponse;
import io.skillgap.backend.framework.service.FrameworkService;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class LearnerDashboardServiceTest {

    private static final String SUBJECT = "learner-subject";
    private static final Long LEARNER_ID = 42L;
    private static final Long TARGET_JOB_ID = 7L;

    @Mock
    private UserProfileService userProfileService;

    @Mock
    private FrameworkService frameworkService;

    @Mock
    private AssessmentSessionService assessmentSessionService;

    @Mock
    private AssessmentScoringService assessmentScoringService;

    @Mock
    private LearnerDashboardMapper dashboardMapper;

    private LearnerDashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new LearnerDashboardService(
                userProfileService,
                frameworkService,
                assessmentSessionService,
                assessmentScoringService,
                dashboardMapper
        );
    }

    @Test
    void getDashboard_withoutTargetProfession_shouldRequestProfessionSelection() {
        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(learner(null));
        when(assessmentSessionService.getActiveSession(LEARNER_ID)).thenReturn(Optional.empty());
        when(assessmentScoringService.countCompletedReports(LEARNER_ID)).thenReturn(0L);

        LearnerDashboardResponse response = dashboardService.getDashboard(SUBJECT);

        assertThat(response.onboardingState()).isEqualTo(DashboardOnboardingState.SELECT_TARGET_PROFESSION);
        assertThat(response.targetProfessionStatus()).isEqualTo(TargetProfessionStatus.NONE);
        assertThat(response.targetProfession()).isNull();
        assertThat(response.assessmentAnalytics()).isNull();
        assertThat(response.learningPath().availability()).isEqualTo(LearningPathAvailability.UNAVAILABLE);
        assertThat(response.learningPath().activeModules()).isEmpty();
        assertThat(response.learningPath().nextMilestones()).isEmpty();
        assertThat(response.learningPath().statusDetail()).contains("US-10 and US-11");
        verify(frameworkService, never()).findActiveJob(anyLong());
    }

    @Test
    void getDashboard_withArchivedTargetProfession_shouldReportArchivedStatus() {
        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(learner(TARGET_JOB_ID));
        when(frameworkService.findActiveJob(TARGET_JOB_ID)).thenReturn(Optional.empty());
        when(assessmentSessionService.getActiveSession(LEARNER_ID)).thenReturn(Optional.empty());
        when(assessmentScoringService.countCompletedReports(LEARNER_ID)).thenReturn(0L);

        LearnerDashboardResponse response = dashboardService.getDashboard(SUBJECT);

        assertThat(response.targetProfessionStatus()).isEqualTo(TargetProfessionStatus.ARCHIVED);
        assertThat(response.targetProfession()).isNull();
        assertThat(response.onboardingState()).isEqualTo(DashboardOnboardingState.SELECT_TARGET_PROFESSION);
    }

    @Test
    void getDashboard_withActiveProfessionAndNoReport_shouldRequestFirstAssessment() {
        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(learner(TARGET_JOB_ID));
        when(frameworkService.findActiveJob(TARGET_JOB_ID)).thenReturn(Optional.of(job()));
        when(assessmentSessionService.getActiveSession(LEARNER_ID)).thenReturn(Optional.empty());
        when(assessmentScoringService.countCompletedReports(LEARNER_ID)).thenReturn(0L);

        LearnerDashboardResponse response = dashboardService.getDashboard(SUBJECT);

        assertThat(response.onboardingState()).isEqualTo(DashboardOnboardingState.START_FIRST_ASSESSMENT);
        assertThat(response.targetProfessionStatus()).isEqualTo(TargetProfessionStatus.ACTIVE);
        assertThat(response.targetProfession()).isNotNull();
        assertThat(response.assessmentAnalytics()).isNull();
    }

    @Test
    void getDashboard_withActiveSession_shouldRequestResume() {
        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(learner(TARGET_JOB_ID));
        when(frameworkService.findActiveJob(TARGET_JOB_ID)).thenReturn(Optional.of(job()));
        when(assessmentSessionService.getActiveSession(LEARNER_ID)).thenReturn(Optional.of(activeSession()));
        when(assessmentScoringService.countCompletedReports(LEARNER_ID)).thenReturn(0L);

        LearnerDashboardResponse response = dashboardService.getDashboard(SUBJECT);

        assertThat(response.onboardingState()).isEqualTo(DashboardOnboardingState.RESUME_FIRST_ASSESSMENT);
        assertThat(response.activeSession()).isNotNull();
        assertThat(response.activeSession().answeredQuestionCount()).isEqualTo(5);
    }

    @Test
    void getDashboard_withCompletedReports_shouldExposeAnalyticsAndReadinessDelta() {
        AssessmentDiagnosticReportSummary latestSummary = summary(501L);
        AssessmentDiagnosticReport latestReport = org.mockito.Mockito.mock(AssessmentDiagnosticReport.class);
        AssessmentResultResponse latestResult = latestResult();
        DashboardAssessmentSummary mappedSummary = new DashboardAssessmentSummary(
                501L,
                TARGET_JOB_ID,
                "DevOps Engineer",
                Instant.parse("2026-12-01T10:00:00Z"),
                12,
                new BigDecimal("62.50"),
                new BigDecimal("0.5500"),
                1,
                0,
                1
        );

        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(learner(TARGET_JOB_ID));
        when(frameworkService.findActiveJob(TARGET_JOB_ID)).thenReturn(Optional.of(job()));
        when(assessmentSessionService.getActiveSession(LEARNER_ID)).thenReturn(Optional.empty());
        when(assessmentScoringService.countCompletedReports(LEARNER_ID)).thenReturn(2L);
        when(assessmentScoringService.findRecentReportSummaries(LEARNER_ID, 5))
                .thenReturn(List.of(latestSummary));
        when(assessmentScoringService.getReport(501L, LEARNER_ID)).thenReturn(latestReport);
        when(dashboardMapper.toAssessmentResult(latestReport)).thenReturn(latestResult);
        when(assessmentScoringService.findPreviousReadinessIndex(LEARNER_ID, TARGET_JOB_ID, 501L))
                .thenReturn(Optional.of(new BigDecimal("0.3000")));
        when(dashboardMapper.toAssessmentSummaries(List.of(latestSummary)))
                .thenReturn(List.of(mappedSummary));

        LearnerDashboardResponse response = dashboardService.getDashboard(SUBJECT);

        assertThat(response.onboardingState()).isEqualTo(DashboardOnboardingState.ACTIVE_ANALYTICS);
        DashboardAssessmentAnalytics analytics = response.assessmentAnalytics();
        assertThat(analytics).isNotNull();
        assertThat(analytics.completedAssessmentsCount()).isEqualTo(2L);
        assertThat(analytics.previousReadinessIndex()).isEqualByComparingTo("0.3000");
        assertThat(analytics.readinessDelta()).isEqualByComparingTo("0.2500");
        assertThat(analytics.prioritySkills())
                .extracting(SkillScore::skillName)
                .containsExactly("Docker");
        assertThat(analytics.recentAssessments()).containsExactly(mappedSummary);
        assertThat(response.learningPath().statusDetail()).contains("US-10 and US-11");
    }

    @Test
    void getDashboard_withSingleReport_shouldOmitReadinessDelta() {
        AssessmentDiagnosticReportSummary latestSummary = summary(501L);
        AssessmentDiagnosticReport latestReport = org.mockito.Mockito.mock(AssessmentDiagnosticReport.class);

        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(learner(TARGET_JOB_ID));
        when(frameworkService.findActiveJob(TARGET_JOB_ID)).thenReturn(Optional.of(job()));
        when(assessmentSessionService.getActiveSession(LEARNER_ID)).thenReturn(Optional.empty());
        when(assessmentScoringService.countCompletedReports(LEARNER_ID)).thenReturn(1L);
        when(assessmentScoringService.findRecentReportSummaries(LEARNER_ID, 5))
                .thenReturn(List.of(latestSummary));
        when(assessmentScoringService.getReport(501L, LEARNER_ID)).thenReturn(latestReport);
        when(dashboardMapper.toAssessmentResult(latestReport)).thenReturn(latestResult());
        when(assessmentScoringService.findPreviousReadinessIndex(LEARNER_ID, TARGET_JOB_ID, 501L))
                .thenReturn(Optional.empty());
        when(dashboardMapper.toAssessmentSummaries(any())).thenReturn(List.of());

        LearnerDashboardResponse response = dashboardService.getDashboard(SUBJECT);

        assertThat(response.assessmentAnalytics()).isNotNull();
        assertThat(response.assessmentAnalytics().previousReadinessIndex()).isNull();
        assertThat(response.assessmentAnalytics().readinessDelta()).isNull();
    }

    @Test
    void getDashboard_forAdministrator_shouldDenyAccess() {
        when(userProfileService.getCurrentUser(SUBJECT)).thenReturn(new UserResponse(
                1L,
                "admin@skillgap.io",
                "Admin User",
                UserRole.ADMIN,
                null
        ));

        assertThatThrownBy(() -> dashboardService.getDashboard(SUBJECT))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Only learners");
        verify(assessmentScoringService, never()).countCompletedReports(anyLong());
    }

    private UserResponse learner(Long targetJobId) {
        return new UserResponse(
                LEARNER_ID,
                "candidate@engineering.org",
                "Candidate User",
                UserRole.LEARNER,
                targetJobId
        );
    }

    private JobDetailResponse job() {
        return new JobDetailResponse(
                TARGET_JOB_ID,
                "DevOps Engineer",
                "Platform delivery and operations.",
                "Platform",
                true,
                List.of()
        );
    }

    private ActiveAssessmentSessionResponse activeSession() {
        return new ActiveAssessmentSessionResponse(
                77L,
                TARGET_JOB_ID,
                "DevOps Engineer",
                Instant.parse("2026-12-01T09:00:00Z"),
                12,
                5
        );
    }

    private AssessmentDiagnosticReportSummary summary(Long assessmentId) {
        return new AssessmentDiagnosticReportSummary(
                assessmentId,
                TARGET_JOB_ID,
                "DevOps Engineer",
                Instant.parse("2026-12-01T10:00:00Z"),
                12,
                new BigDecimal("62.50"),
                new BigDecimal("0.5500"),
                1,
                0,
                1
        );
    }

    private AssessmentResultResponse latestResult() {
        return new AssessmentResultResponse(
                501L,
                TARGET_JOB_ID,
                "DevOps Engineer",
                Instant.parse("2026-12-01T10:00:00Z"),
                12,
                new BigDecimal("62.50"),
                new BigDecimal("0.5500"),
                1,
                1,
                0,
                1,
                null,
                List.of(
                        new SkillScore(10L, "Docker", 2, 4, -2, DiagnosticGapSeverity.CRITICAL_GAP, "Container packaging not demonstrated."),
                        new SkillScore(11L, "Kubernetes", 3, 3, 0, DiagnosticGapSeverity.BENCHMARK_MET, "Baseline orchestration confirmed.")
                )
        );
    }
}
