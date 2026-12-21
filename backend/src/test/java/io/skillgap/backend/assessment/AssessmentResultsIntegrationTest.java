package io.skillgap.backend.assessment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.AdministrativeAuditLogRepository;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.assessment.domain.ModelStatus;
import io.skillgap.backend.assessment.domain.RecommendationProvenance;
import io.skillgap.backend.assessment.domain.RecommendationSource;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import io.skillgap.backend.assessment.service.AssessmentEvaluationCommand;
import io.skillgap.backend.assessment.service.AssessmentScoringService;
import io.skillgap.backend.assessment.service.CompetencyEvidence;
import io.skillgap.backend.assessment.service.QuestionEvidence;
import io.skillgap.backend.authentication.security.JwtTokenService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssessmentResultsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AssessmentScoringService scoringService;

    @Autowired
    private AssessmentDiagnosticReportRepository reportRepository;

    @Autowired
    private AdministrativeAuditLogRepository auditLogRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private UserAccount learner;
    private UserAccount otherLearner;
    private UserAccount administrator;

    @BeforeEach
    void setUp() {
        reportRepository.deleteAll();
        auditLogRepository.deleteAll();
        userAccountRepository.deleteAll();
        learner = userAccountRepository.save(new UserAccount(
                "diagnostic-owner@skillgap.io",
                "password",
                "Diagnostic Owner",
                UserRole.LEARNER
        ));
        otherLearner = userAccountRepository.save(new UserAccount(
                "diagnostic-other@skillgap.io",
                "password",
                "Other Learner",
                UserRole.LEARNER
        ));
        administrator = userAccountRepository.save(new UserAccount(
                "diagnostic-admin@skillgap.io",
                "password",
                "Diagnostic Admin",
                UserRole.ADMIN
        ));
        scoringService.evaluate(command(learner.getId()));
    }

    @Test
    void getResults_forOwningLearner_shouldReturnPersistedDiagnosticReport() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/1104/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokenService.createToken(learner)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.assessmentId").value(1104))
                .andExpect(jsonPath("$.targetJobTitle").value("Cloud Platform Engineer"))
                .andExpect(jsonPath("$.questionCount").value(3))
                .andExpect(jsonPath("$.criticalGapsCount").value(1))
                .andExpect(jsonPath("$.moderateGapsCount").value(0))
                .andExpect(jsonPath("$.metBenchmarksCount").value(1))
                .andExpect(jsonPath("$.provenance").doesNotExist())
                .andExpect(jsonPath("$.skillScores[0].skillName").value("Container orchestration"))
                .andExpect(jsonPath("$.skillScores[0].gap").value(-2))
                .andExpect(jsonPath("$.skillScores[0].severity").value("CRITICAL_GAP"))
                .andExpect(jsonPath("$.skillScores[1].skillName").value("CI/CD reliability"))
                .andExpect(jsonPath("$.skillScores[1].severity").value("BENCHMARK_MET"));
    }

    @Test
    void getHistory_returnsOnlyAuthenticatedLearnersReportsNewestFirst() throws Exception {
        scoringService.evaluate(new AssessmentEvaluationCommand(
                1105L, learner.getId(), 4L, "Cloud Platform Engineer",
                Instant.parse("2026-12-01T12:00:00Z"), command(learner.getId()).competencies()));
        scoringService.evaluate(new AssessmentEvaluationCommand(
                1106L, otherLearner.getId(), 4L, "Cloud Platform Engineer",
                Instant.parse("2026-12-02T12:00:00Z"), command(otherLearner.getId()).competencies()));

        mockMvc.perform(get("/api/v1/assessments/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokenService.createToken(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assessmentId").value(1105))
                .andExpect(jsonPath("$[1].assessmentId").value(1104))
                .andExpect(jsonPath("$[2]").doesNotExist());
    }

    @Test
    void getResults_withAttachedRecommendationMetadata_shouldReturnProvenance() throws Exception {
        scoringService.attachProvenance(
                1104L,
                learner.getId(),
                RecommendationProvenance.create(
                        "R-593",
                        RecommendationSource.ML_MODEL,
                        ModelStatus.ONLINE,
                        "recommender-onnx-1.1.0",
                        new BigDecimal("0.8600"),
                        "Ranked by role criticality and prerequisite order."
                )
        );

        mockMvc.perform(get("/api/v1/assessments/1104/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokenService.createToken(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provenance.recommendationId").value("R-593"))
                .andExpect(jsonPath("$.provenance.recommendationSource").value("ML_MODEL"))
                .andExpect(jsonPath("$.provenance.modelStatus").value("ONLINE"))
                .andExpect(jsonPath("$.provenance.modelVersion").value("recommender-onnx-1.1.0"))
                .andExpect(jsonPath("$.provenance.confidenceScore").value(0.86))
                .andExpect(jsonPath("$.provenance.summary")
                        .value("Ranked by role criticality and prerequisite order."));
    }

    @Test
    void getResults_forDifferentLearner_shouldReturnProblemDetail404() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/1104/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokenService.createToken(otherLearner)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Assessment diagnostic report not found"));
    }

    @Test
    void getResults_forAdministrator_shouldReturnProblemDetail403() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/1104/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokenService.createToken(administrator)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getResults_withoutAuthentication_shouldReturnProblemDetail401() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/1104/results"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void getResults_withInvalidAssessmentId_shouldReturnProblemDetail400() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/0/results")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokenService.createToken(learner)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    private AssessmentEvaluationCommand command(Long learnerId) {
        return new AssessmentEvaluationCommand(
                1104L,
                learnerId,
                4L,
                "Cloud Platform Engineer",
                Instant.parse("2026-11-25T12:00:00Z"),
                List.of(
                        new CompetencyEvidence(
                                1L,
                                "Container orchestration",
                                4,
                                List.of(
                                        new QuestionEvidence(
                                                2,
                                                true,
                                                "Routine container operations were demonstrated."
                                        ),
                                        new QuestionEvidence(
                                                4,
                                                false,
                                                "Pod eviction and rollout diagnosis need reinforcement."
                                        )
                                )
                        ),
                        new CompetencyEvidence(
                                2L,
                                "CI/CD reliability",
                                3,
                                List.of(new QuestionEvidence(
                                        3,
                                        true,
                                        "Pipeline promotion and rollback were handled correctly."
                                ))
                        )
                )
        );
    }
}
