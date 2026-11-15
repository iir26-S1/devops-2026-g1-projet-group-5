package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlModuleRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlPriorityGap;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecommendationIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private JobRepository jobs;

    @Autowired
    private SkillRepository skills;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockBean
    private MlInferenceClient mlClient;

    private UserAccount learner;
    private Job devOps;
    private Long kubernetesId;
    private String token;

    @BeforeEach
    void setUp() {
        devOps = jobs.findByTitleIgnoreCase("DevOps Engineer").orElseThrow();
        kubernetesId = skills.findByNameIgnoreCase("Kubernetes").orElseThrow().getId();

        learner = users.findByEmail("recommendation-learner@skillgap.io")
                .orElseGet(() -> users.save(new UserAccount(
                        "recommendation-learner@skillgap.io",
                        passwordEncoder.encode("recommendation-pass-1"),
                        "Recommendation Learner",
                        UserRole.LEARNER
                )));
        learner.selectTargetJob(devOps);
        learner = users.save(learner);
        token = jwtTokenService.createToken(learner);
    }

    private MlGapPredictionResponse prediction() {
        return new MlGapPredictionResponse(
                learner.getId(),
                devOps.getId(),
                0.55,
                List.of(new MlPriorityGap(kubernetesId, "Kubernetes", 1, 4, 3, "CRITICAL", 0.75))
        );
    }

    private MlLearningPathResponse path() {
        return new MlLearningPathResponse(
                learner.getId(),
                devOps.getId(),
                "ML_MODEL",
                "ONLINE",
                "content-tfidf-1.1.0",
                "a".repeat(64),
                Instant.parse("2026-11-15T10:00:00Z"),
                List.of(new MlModuleRecommendation(
                        2L,
                        "Kubernetes Basics",
                        "Cloud Native Computing Foundation",
                        "https://kubernetes.io/docs/tutorials/kubernetes-basics/",
                        "DOCUMENTATION",
                        "BEGINNER",
                        "en",
                        "FREE",
                        kubernetesId,
                        "Kubernetes",
                        4,
                        1.0,
                        1.0,
                        "Targets Kubernetes: observed L1 against required L4"
                ))
        );
    }

    private String body() {
        return "{\"skillAssessments\":[{\"skillId\":%d,\"currentLevel\":1}]}".formatted(kubernetesId);
    }

    @Test
    void recommendationResponseCarriesModelProvenance() throws Exception {
        when(mlClient.predictGaps(any())).thenReturn(prediction());
        when(mlClient.recommendLearningPath(any())).thenReturn(path());

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendationSource").value("ML_MODEL"))
                .andExpect(jsonPath("$.modelStatus").value("ONLINE"))
                .andExpect(jsonPath("$.modelVersion").value("content-tfidf-1.1.0"))
                .andExpect(jsonPath("$.confidenceScore").value(1.0))
                .andExpect(jsonPath("$.overallReadinessIndex").value(0.55))
                .andExpect(jsonPath("$.gaps[0].skillId").value(kubernetesId))
                .andExpect(jsonPath("$.gaps[0].severity").value("CRITICAL"))
                .andExpect(jsonPath("$.recommendations[0].resourceId").value(2))
                .andExpect(jsonPath("$.recommendations[0].provider")
                        .value("Cloud Native Computing Foundation"))
                .andExpect(jsonPath("$.recommendations[0].difficulty").value("BEGINNER"))
                .andExpect(jsonPath("$.recommendations[0].targetSkillId").value(kubernetesId))
                .andExpect(jsonPath("$.recommendations[0].estimatedHours").value(4))
                .andExpect(jsonPath("$.recommendations[0].confidenceScore").value(1.0))
                .andExpect(jsonPath("$.recommendations[0].gapSeverity").value("CRITICAL"))
                .andExpect(jsonPath("$.recommendations[0].justification").exists());
    }

    @Test
    void mlOutageReturnsServiceUnavailableProblemDetail() throws Exception {
        when(mlClient.predictGaps(any())).thenThrow(new MlServiceUnavailableException("down"));

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void unknownObservedCompetencyIsRejected() throws Exception {
        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillAssessments\":[{\"skillId\":999999,\"currentLevel\":2}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void observedLevelOutsideTheScaleIsRejected() throws Exception {
        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillAssessments\":[{\"skillId\":%d,\"currentLevel\":9}]}"
                                .formatted(kubernetesId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyAssessmentListIsRejected() throws Exception {
        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillAssessments\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void noGapProducesEmptyRecommendationsWithModelProvenance() throws Exception {
        when(mlClient.predictGaps(any())).thenReturn(new MlGapPredictionResponse(
                learner.getId(), devOps.getId(), 1.0, List.of()));

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations").isEmpty())
                .andExpect(jsonPath("$.recommendationSource").value("ML_MODEL"))
                .andExpect(jsonPath("$.confidenceScore").value(0.0));
    }

    @Test
    void confidenceScoreStaysWithinTheUnitInterval() throws Exception {
        when(mlClient.predictGaps(any())).thenReturn(prediction());
        when(mlClient.recommendLearningPath(any())).thenReturn(path());

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confidenceScore").isNumber())
                .andExpect(jsonPath("$.confidenceScore").value(
                        allOf(
                                greaterThanOrEqualTo(0.0),
                                lessThanOrEqualTo(1.0))));
    }

    @Test
    void mlRankingWithoutMatchingResourceIsReportedAsConflict() throws Exception {
        when(mlClient.predictGaps(any())).thenReturn(prediction());
        when(mlClient.recommendLearningPath(any())).thenReturn(new MlLearningPathResponse(
                learner.getId(),
                devOps.getId(),
                "ML_MODEL",
                "ONLINE",
                "content-tfidf-1.1.0",
                "a".repeat(64),
                Instant.now(),
                List.of()
        ));

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mvc.perform(post("/api/v1/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void learnerWithoutTargetProfessionIsRejected() throws Exception {
        learner.selectTargetJob(null);
        users.save(learner);
        String anonymousTargetToken = jwtTokenService.createToken(learner);

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + anonymousTargetToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isConflict());
    }

    @Test
    void catalogSnapshotSentToMlContainsOnlyRealResources() throws Exception {
        when(mlClient.predictGaps(any())).thenReturn(prediction());
        when(mlClient.recommendLearningPath(any())).thenAnswer(invocation -> {
            MlLearningPathRequest request = invocation.getArgument(0, MlLearningPathRequest.class);
            assertThat(request.resourceCandidates()).isNotEmpty();
            assertThat(request.resourceCandidates())
                    .allSatisfy(candidate -> {
                        assertThat(candidate.url()).startsWith("https://");
                        assertThat(candidate.estimatedHours()).isGreaterThan(0);
                        assertThat(candidate.skills()).isNotEmpty();
                        assertThat(candidate.provider()).isNotBlank();
                        assertThat(candidate.difficulty()).isIn("BEGINNER", "INTERMEDIATE", "ADVANCED");
                    });
            return path();
        });

        mvc.perform(post("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body()))
                .andExpect(status().isOk());
    }
}