package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlCourseRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
class LearningPathControllerIntegrationTest {

    private static final String ENDPOINT = "/api/v1/learners/me/learning-path";
    private static final String BODY = "{\"maxRecommendations\":3}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RequirementRepository requirementRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockBean
    private MlInferenceClient mlInferenceClient;

    @MockBean
    private SkillLevelProvider skillLevelProvider;

    private UserAccount learner;
    private UserAccount otherLearner;
    private UserAccount admin;
    private Job job;
    private Skill skill;

    @BeforeEach
    void setUp() {
        userAccountRepository.deleteAll();

        learner = userAccountRepository.save(new UserAccount(
                "learner@skillgap.io", passwordEncoder.encode("secret-pass-1"), "Learner One", UserRole.LEARNER));
        otherLearner = userAccountRepository.save(new UserAccount(
                "other@skillgap.io", passwordEncoder.encode("secret-pass-2"), "Learner Two", UserRole.LEARNER));
        admin = userAccountRepository.save(new UserAccount(
                "admin@skillgap.io", passwordEncoder.encode("secret-pass-3"), "Admin One", UserRole.ADMIN));

        job = jobRepository.findByTitleIgnoreCase("DevOps Engineer").orElseThrow();
        learner.selectTargetJob(job);
        learner = userAccountRepository.save(learner);

        skill = skillRepository.findAll().stream()
                .filter(candidate -> requirementRepository
                        .findByJobIdAndSkillId(job.getId(), candidate.getId()).isPresent())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Framework seed has no requirement for DevOps Engineer"));

        when(mlInferenceClient.predictGaps(any())).thenReturn(new MlGapPredictionResponse(
                Math.toIntExact(learner.getId()), Math.toIntExact(job.getId()), 0.5, List.of()));
    }

    private int requiredTargetLevel() {
        return requirementRepository.findByJobIdAndSkillId(job.getId(), skill.getId())
                .orElseThrow()
                .getTargetLevel();
    }

    private MlLearningPathResponse okResponse(long learnerId) {
        return new MlLearningPathResponse(
                Math.toIntExact(learnerId), "ML_MODEL", "ONLINE", "sha256:d0aed7c64e68",
                List.of(new MlCourseRecommendation(
                        "2", "DevOps Fundamentals", "Advancing Women in Tech", 1, 10, "BEGINNER", 0.6471,
                        List.of("Docker"))));
    }

    private void givenAssessmentAt(int currentLevel) {
        when(skillLevelProvider.assessedLevels(learner.getId()))
                .thenReturn(requirementRepository.findByJobIdAndSkillActiveTrue(job.getId()).stream()
                        .map(requirement -> new AssessedSkillLevel(requirement.getSkill().getId(),
                                requirement.getSkill().getId().equals(skill.getId())
                                        ? currentLevel : requirement.getTargetLevel(),
                                requirement.getSkill().getId().equals(skill.getId())
                                        ? 5 : requirement.getTargetLevel()))
                        .toList());
    }

    @Test
    void learnerWithAssessmentReceivesRecommendationsAndProvenance() throws Exception {
        givenAssessmentAt(2);
        when(skillLevelProvider.acquiredSkillIds(learner.getId())).thenReturn(List.of(skill.getId()));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse(learner.getId()));
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnerId").value(learner.getId()))
                .andExpect(jsonPath("$.recommendationSource").value("ML_MODEL"))
                .andExpect(jsonPath("$.modelStatus").value("ONLINE"))
                .andExpect(jsonPath("$.modelVersion").value("sha256:d0aed7c64e68"))
                .andExpect(jsonPath("$.recommendations[0].provider").value("Advancing Women in Tech"))
                .andExpect(jsonPath("$.recommendations[0].estimatedHours").value(10));
    }

    @Test
    void absentAssessmentReturns409InsteadOfInventingLevels() throws Exception {
        when(skillLevelProvider.assessedLevels(learner.getId())).thenReturn(List.of());
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(Matchers.containsString("No assessed skill levels")));

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void learnerAlreadyAtEveryTargetLevelGets409NotFakeRecommendations() throws Exception {
        givenAssessmentAt(requiredTargetLevel());
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(Matchers.containsString("already reaches the target level")));

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void targetLevelSentToTheModelIsTheJobRequirement() throws Exception {
        int required = requiredTargetLevel();
        // The provider claims target 5; the job requirement must win.
        givenAssessmentAt(1);
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse(learner.getId()));
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk());

        ArgumentCaptor<MlLearningPathRequest> captor = ArgumentCaptor.forClass(MlLearningPathRequest.class);
        verify(mlInferenceClient).recommendLearningPath(captor.capture());

        assertThat(captor.getValue().prioritySkills().getFirst().currentLevel()).isEqualTo(1);
        assertThat(captor.getValue().prioritySkills().getFirst().targetLevel()).isEqualTo(required);
    }

    @Test
    void clientCannotSupplyLevelsInThePayload() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maxRecommendations": 3,
                                  "prioritySkills": [{"skillId": 1, "currentLevel": 5, "targetLevel": 5}],
                                  "acquiredSkillIds": [1, 2, 3]
                                }
                                """))
                .andExpect(status().isConflict());

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void learnerIdentityAlwaysComesFromTheToken() throws Exception {
        when(skillLevelProvider.assessedLevels(otherLearner.getId())).thenReturn(List.of());
        String token = jwtTokenService.createToken(otherLearner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict());

        verify(skillLevelProvider, never()).assessedLevels(learner.getId());
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(mlInferenceClient);
        verifyNoInteractions(skillLevelProvider);
    }

    @Test
    void adminWithoutLearnerRoleIsForbidden() throws Exception {
        String token = jwtTokenService.createToken(admin);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(mlInferenceClient);
        verifyNoInteractions(skillLevelProvider);
    }

    @Test
    void mlUnavailabilityReturns503ProblemDetail() throws Exception {
        givenAssessmentAt(2);
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException("unreachable"));
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.title").value("Service Unavailable"));
    }

    @Test
    void invalidRecommendationPayloadReturns503InsteadOfSuccess() throws Exception {
        givenAssessmentAt(2);
        String token = jwtTokenService.createToken(learner);
        List<MlLearningPathResponse> invalidResponses = List.of(
                new MlLearningPathResponse(learner.getId().intValue(), "ML_MODEL", "ONLINE", "v1", null),
                new MlLearningPathResponse(learner.getId().intValue(), "RULE_ENGINE", "ONLINE", "v1", List.of()),
                new MlLearningPathResponse(learner.getId().intValue(), "ML_MODEL", "UNAVAILABLE", "v1", List.of()),
                new MlLearningPathResponse(learner.getId().intValue(), "ML_MODEL", "ONLINE", " ", List.of()));
        for (MlLearningPathResponse response : invalidResponses) {
            when(mlInferenceClient.recommendLearningPath(any())).thenReturn(response);
            mockMvc.perform(post(ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(BODY))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.recommendations").doesNotExist());
        }
    }

    @Test
    void mlTimeoutReturns503() throws Exception {
        givenAssessmentAt(2);
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException(
                        "ML service could not be reached for /recommend-learning-path",
                        new java.net.SocketTimeoutException("Read timed out")));
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void unavailableResponseCarriesNoSubstituteRecommendationsOrProvenance() throws Exception {
        givenAssessmentAt(2);
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException("unreachable"));
        String token = jwtTokenService.createToken(learner);

        String body = mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("recommendations");
        assertThat(body).doesNotContain("ML_MODEL");
        assertThat(body).doesNotContain("RULE_ENGINE");
        assertThat(body).doesNotContain("modelVersion");
        assertThat(body).doesNotContain("confidenceScore");

        // No personal data may escape through the problem detail, whichever message was raised.
        assertThat(body).doesNotContain("learner@skillgap.io");
        assertThat(body).doesNotContain(learner.getFullName());
        assertThat(body).doesNotContain("secret-pass-1");
        assertThat(body).doesNotContain(token);
        assertThat(body).doesNotContain(String.valueOf(learner.getId()));
    }

    @Test
    void unavailabilityDetailIsGenericAndLeaksNoPayload() throws Exception {
        givenAssessmentAt(2);
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException(
                        "ML service returned HTTP 500 for /recommend-learning-path"));
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value(
                        "The recommendation engine is currently unavailable. Please retry later."));
    }

    @Test
    void missingAssessmentStillReturnsConflictNotServiceUnavailable() throws Exception {
        when(skillLevelProvider.assessedLevels(learner.getId())).thenReturn(List.of());
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void unavailableServiceIsNeverMaskedByASuccessfulRetryPayload() throws Exception {
        givenAssessmentAt(2);
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException("unreachable"))
                .thenReturn(okResponse(learner.getId()));
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isServiceUnavailable());

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendationSource").value("ML_MODEL"));
    }

    @Test
    void missingMaxRecommendationsIsRejected() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mlInferenceClient);
    }

    @Test
    void outOfRangeMaxRecommendationsIsRejected() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxRecommendations\":0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxRecommendations\":21}"))
                .andExpect(status().isBadRequest());
    }
}
