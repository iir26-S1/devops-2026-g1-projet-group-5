package io.skillgap.backend.learningpath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.learningpath.domain.CurriculumStatus;
import io.skillgap.backend.learningpath.domain.LearningCurriculum;
import io.skillgap.backend.learningpath.repository.LearningCurriculumRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.dto.MlCourseRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearningCurriculumIntegrationTest {

    private static final String ENDPOINT = "/api/v1/learners/me/learning-path/curriculum";
    private static final String GENERATE_BODY = "{\"maxRecommendations\":5}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private RequirementRepository requirementRepository;

    @Autowired
    private LearningResourceRepository learningResourceRepository;

    @Autowired
    private LearningCurriculumRepository learningCurriculumRepository;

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
    private Skill docker;
    private Skill kubernetes;
    private LearningResource dockerResource;
    private LearningResource kubernetesResource;

    @BeforeEach
    void setUp() {
        learningCurriculumRepository.deleteAll();
        userAccountRepository.deleteAll();

        String suffix = UUID.randomUUID().toString();
        job = jobRepository.saveAndFlush(new Job("DevOps Engineer " + suffix, "Curriculum fixture", "Test"));
        docker = skillRepository.saveAndFlush(new Skill("Docker " + suffix, "Containers", "Container runtime"));
        kubernetes = skillRepository.saveAndFlush(new Skill("Kubernetes " + suffix, "Orchestration", "Cluster scheduling"));
        job.getSkills().add(new JobSkillRequirement(job, docker, 4));
        job.getSkills().add(new JobSkillRequirement(job, kubernetes, 4));
        job = jobRepository.saveAndFlush(job);

        dockerResource = learningResourceRepository.saveAndFlush(resource(
                "Docker Getting Started " + suffix,
                "https://coursera.org/learn/docker-" + suffix,
                "Coursera",
                ResourceDifficulty.BEGINNER,
                ResourceAccessType.FREE,
                8,
                docker));
        kubernetesResource = learningResourceRepository.saveAndFlush(resource(
                "Kubernetes Advanced " + suffix,
                "https://udemy.com/kubernetes-" + suffix,
                "Udemy",
                ResourceDifficulty.ADVANCED,
                ResourceAccessType.SUBSCRIPTION,
                12,
                kubernetes));

        learner = userAccountRepository.saveAndFlush(new UserAccount(
                "curriculum-learner-" + suffix + "@skillgap.io",
                "secret-pass-1",
                "Curriculum Learner",
                UserRole.LEARNER));
        learner.selectTargetJob(job);
        learner = userAccountRepository.saveAndFlush(learner);

        otherLearner = userAccountRepository.saveAndFlush(new UserAccount(
                "curriculum-other-" + suffix + "@skillgap.io",
                "secret-pass-2",
                "Other Learner",
                UserRole.LEARNER));
        otherLearner.selectTargetJob(job);
        otherLearner = userAccountRepository.saveAndFlush(otherLearner);

        admin = userAccountRepository.saveAndFlush(new UserAccount(
                "curriculum-admin-" + suffix + "@skillgap.io",
                "secret-pass-3",
                "Curriculum Admin",
                UserRole.ADMIN));

        when(mlInferenceClient.predictGaps(any())).thenReturn(new MlGapPredictionResponse(
                Math.toIntExact(learner.getId()), Math.toIntExact(job.getId()), 0.5, List.of()));
        givenAssessmentAt(1);
        when(mlInferenceClient.recommendLearningPath(any())).thenAnswer(invocation -> roadmap());
    }

    private static LearningResource resource(
            String title,
            String url,
            String provider,
            ResourceDifficulty difficulty,
            ResourceAccessType accessType,
            int estimatedHours,
            Skill skill
    ) {
        LearningResource resource = new LearningResource(
                title,
                url,
                provider,
                "Fixture resource for the learning curriculum integration test.",
                ResourceType.COURSE,
                difficulty,
                "en",
                accessType,
                estimatedHours,
                new LinkedHashSet<>(List.of(skill)));
        resource.setCatalogCourseId(UUID.randomUUID().toString());
        return resource;
    }

    private void givenAssessmentAt(int currentLevel) {
        when(skillLevelProvider.assessedLevels(learner.getId())).thenReturn(List.of(
                new AssessedSkillLevel(docker.getId(), currentLevel, 5),
                new AssessedSkillLevel(kubernetes.getId(), currentLevel, 5)));
        when(skillLevelProvider.assessedLevels(otherLearner.getId())).thenReturn(List.of(
                new AssessedSkillLevel(docker.getId(), currentLevel, 5),
                new AssessedSkillLevel(kubernetes.getId(), currentLevel, 5)));
    }

    private MlLearningPathResponse roadmap() {
        return new MlLearningPathResponse(
                Math.toIntExact(learner.getId()),
                "ML_MODEL",
                "ONLINE",
                "sha256:curriculum",
                List.of(
                        new MlCourseRecommendation(
                                kubernetesResource.getCatalogCourseId(),
                                kubernetesResource.getTitle(),
                                "Udemy",
                                Math.toIntExact(kubernetes.getId()),
                                12,
                                "ADVANCED",
                                0.71,
                                List.of(kubernetes.getName())),
                        new MlCourseRecommendation(
                                dockerResource.getCatalogCourseId(),
                                dockerResource.getTitle(),
                                "Coursera",
                                Math.toIntExact(docker.getId()),
                                8,
                                "BEGINNER",
                                0.93,
                                List.of(docker.getName(), kubernetes.getName()))));
    }

    private String token(UserAccount account) {
        return "Bearer " + jwtTokenService.createToken(account);
    }

    private LearningCurriculum storedCurriculum() {
        return learningCurriculumRepository.findAll().stream()
                .max(java.util.Comparator.comparing(curriculum -> curriculum.getId() == null ? 0L : curriculum.getId()))
                .map(curriculum -> learningCurriculumRepository.findWithMilestonesById(curriculum.getId())
                        .orElseThrow(() -> new IllegalStateException(
                                "Curriculum " + curriculum.getId() + " disappeared between queries")))
                .orElseThrow(() -> new IllegalStateException("No learning curriculum was persisted"));
    }

    private List<LearningCurriculum> storedCurriculaByStatus(CurriculumStatus status) {
        return learningCurriculumRepository.findAll().stream()
                .filter(curriculum -> curriculum.getStatus() == status)
                .map(curriculum -> learningCurriculumRepository.findWithMilestonesById(curriculum.getId())
                        .orElseThrow(() -> new IllegalStateException(
                                "Curriculum " + curriculum.getId() + " disappeared between queries")))
                .toList();
    }

    @Test
    void generate_whenRecommendationsCoverCompetencies_shouldSnapshotCatalogDetailsInPrerequisiteOrder()
            throws Exception {
        String body = mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curriculumId").isNumber())
                .andExpect(jsonPath("$.targetJobId").value(job.getId()))
                .andExpect(jsonPath("$.targetJobTitle").value(job.getTitle()))
                .andExpect(jsonPath("$.recommendationSource").value("ML_MODEL"))
                .andExpect(jsonPath("$.modelStatus").value("ONLINE"))
                .andExpect(jsonPath("$.totalMilestones").value(2))
                .andExpect(jsonPath("$.completedMilestones").value(0))
                .andExpect(jsonPath("$.progressPercentage").value(0))
                .andExpect(jsonPath("$.milestones[0].order").value(1))
                .andExpect(jsonPath("$.milestones[0].title").value(dockerResource.getTitle()))
                .andExpect(jsonPath("$.milestones[0].provider").value("Coursera"))
                .andExpect(jsonPath("$.milestones[0].accessBadge").value("FREE"))
                .andExpect(jsonPath("$.milestones[0].difficulty").value("BEGINNER"))
                .andExpect(jsonPath("$.milestones[0].estimatedHours").value(8))
                .andExpect(jsonPath("$.milestones[0].observedLevel").value(1))
                .andExpect(jsonPath("$.milestones[0].targetLevel").value(4))
                .andExpect(jsonPath("$.milestones[0].resourceUrl").value(dockerResource.getUrl()))
                .andExpect(jsonPath("$.milestones[1].order").value(2))
                .andExpect(jsonPath("$.milestones[1].title").value(kubernetesResource.getTitle()))
                .andExpect(jsonPath("$.milestones[1].accessBadge").value("SUBSCRIPTION"))
                .andExpect(jsonPath("$.milestones[1].difficulty").value("ADVANCED"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).doesNotContain("confidenceScore");

        LearningCurriculum stored = storedCurriculum();
        assertThat(stored.getStatus()).isEqualTo(CurriculumStatus.ACTIVE);
        assertThat(stored.getMilestones()).hasSize(2);
        assertThat(stored.getMilestones().get(0).getTargetSkillName()).isEqualTo(docker.getName());
    }

    @Test
    void active_whenNoCurriculumWasGenerated_shouldReturn404ProblemDetail() throws Exception {
        mockMvc.perform(get(ENDPOINT + "/active")
                        .header(HttpHeaders.AUTHORIZATION, token(learner)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateMilestone_whenCompletionIsRecorded_shouldRecomputeProgress() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        Long milestoneId = storedCurriculum().getMilestones().get(0).getId();

        mockMvc.perform(put(ENDPOINT + "/milestones/" + milestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedMilestones").value(1))
                .andExpect(jsonPath("$.progressPercentage").value(50))
                .andExpect(jsonPath("$.milestones[0].completed").value(true))
                .andExpect(jsonPath("$.milestones[0].completedAt").isNotEmpty());

        mockMvc.perform(get(ENDPOINT + "/active")
                        .header(HttpHeaders.AUTHORIZATION, token(learner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercentage").value(50))
                .andExpect(jsonPath("$.milestones[0].completedAt").isNotEmpty());
    }

    @Test
    void updateMilestone_whenCompletionIsReopened_shouldClearTheCompletionInstant() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        Long milestoneId = storedCurriculum().getMilestones().get(0).getId();

        mockMvc.perform(put(ENDPOINT + "/milestones/" + milestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(put(ENDPOINT + "/milestones/" + milestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercentage").value(0))
                .andExpect(jsonPath("$.milestones[0].completed").value(false))
                .andExpect(jsonPath("$.milestones[0].completedAt").doesNotExist());

        assertThat(storedCurriculum().getMilestones().get(0).getCompletedAt()).isNull();
    }

    @Test
    void updateMilestone_whenMilestoneBelongsToAnotherLearner_shouldReturn404() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        Long milestoneId = storedCurriculum().getMilestones().get(0).getId();

        mockMvc.perform(put(ENDPOINT + "/milestones/" + milestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(otherLearner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertThat(storedCurriculum().getCompletedMilestoneCount()).isZero();
    }

    @Test
    void updateMilestone_whenResourceIsArchived_shouldReturn409AndKeepMilestonePending() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        LearningCurriculum stored = storedCurriculum();
        Long milestoneId = stored.getMilestones().get(0).getId();
        LearningResource archived = learningResourceRepository.findById(dockerResource.getId()).orElseThrow();
        archived.setActive(false);
        learningResourceRepository.saveAndFlush(archived);

        mockMvc.perform(put(ENDPOINT + "/milestones/" + milestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        assertThat(storedCurriculum().getCompletedMilestoneCount()).isZero();
    }

    @Test
    void generate_whenAssessmentIsMissing_shouldReturn409AndPersistNothing() throws Exception {
        when(skillLevelProvider.assessedLevels(learner.getId())).thenReturn(List.of());

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        verify(mlInferenceClient, never()).recommendLearningPath(any());
        assertThat(learningCurriculumRepository.findAll()).isEmpty();
    }

    @Test
    void generate_whenCatalogIdDiffersFromDatabaseId_shouldPersistCourse80() throws Exception {
        LearningResource course = learningResourceRepository.findByUrlIgnoreCase(
                "https://www.coursera.org/learn/c-programming-using-linux-tools-and-libraries").orElseThrow();
        assertThat(course.getId()).isNotEqualTo(80L);
        Skill linux = skillRepository.findByNameIgnoreCase("Linux Administration").orElseThrow();
        job.getSkills().add(new JobSkillRequirement(job, linux, 3));
        jobRepository.saveAndFlush(job);
        when(skillLevelProvider.assessedLevels(learner.getId())).thenReturn(List.of(
                new AssessedSkillLevel(docker.getId(), 1, 5),
                new AssessedSkillLevel(kubernetes.getId(), 1, 5),
                new AssessedSkillLevel(linux.getId(), 1, 5)));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(new MlLearningPathResponse(
                Math.toIntExact(learner.getId()), "ML_MODEL", "ONLINE", "sha256:curriculum",
                List.of(new MlCourseRecommendation("80", "C Programming: Using Linux Tools and Libraries - 7",
                        "Dartmouth College", Math.toIntExact(linux.getId()),
                        9, "BEGINNER", 0.9, List.of(linux.getName())))));

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.milestones[0].resourceId").value(course.getId()));
        assertThat(storedCurriculum().getMilestones().getFirst().getResourceId()).isEqualTo(course.getId());
    }

    @Test
    void generate_whenRecommendationIdRefersToDifferentCourse_shouldRejectIt() throws Exception {
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(new MlLearningPathResponse(
                Math.toIntExact(learner.getId()), "ML_MODEL", "ONLINE", "sha256:curriculum",
                List.of(new MlCourseRecommendation(dockerResource.getCatalogCourseId(),
                        "Different course", "Another provider", Math.toIntExact(docker.getId()),
                        8, "BEGINNER", 0.9, List.of(docker.getName())))));

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isConflict());
        assertThat(learningCurriculumRepository.findAll()).isEmpty();
    }

    @Test
    void generate_whenRecommendationIsMissingFromCatalog_shouldReturn409InsteadOfInventingAMilestone()
            throws Exception {
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(new MlLearningPathResponse(
                Math.toIntExact(learner.getId()),
                "ML_MODEL",
                "ONLINE",
                "sha256:curriculum",
                List.of(new MlCourseRecommendation(
                        "999999",
                        "Ghost Course",
                        "Unknown",
                        Math.toIntExact(docker.getId()),
                        8,
                        "BEGINNER",
                        0.9,
                        List.of(docker.getName())))));

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertThat(learningCurriculumRepository.findAll()).isEmpty();
    }

    @Test
    void generate_whenLearnerGeneratesTwice_shouldSupersedeThePreviousCurriculumAndKeepCompletedMilestones()
            throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        Long firstMilestoneId = storedCurriculum().getMilestones().get(0).getId();
        mockMvc.perform(put(ENDPOINT + "/milestones/" + firstMilestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk());

        var completedAt = storedCurriculum().getMilestones().get(0).getCompletedAt();
        assertThat(completedAt).isNotNull();

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedMilestones").value(1))
                .andExpect(jsonPath("$.milestones[0].completed").value(true))
                .andExpect(jsonPath("$.milestones[0].completedAt").value(completedAt.toString()));

        assertThat(storedCurriculum().getMilestones().get(0).getCompletedAt()).isEqualTo(completedAt);

        assertThat(storedCurriculaByStatus(CurriculumStatus.ACTIVE)).hasSize(1);
        assertThat(storedCurriculaByStatus(CurriculumStatus.SUPERSEDED)).hasSize(1);
        assertThat(learningCurriculumRepository.findAll()).hasSize(2);
    }

    @Test
    void generate_whenRecommendationTargetsTheCoursesSecondCompetency_shouldNameTheTargetedCompetency()
            throws Exception {
        when(mlInferenceClient.recommendLearningPath(any())).thenAnswer(invocation -> new MlLearningPathResponse(
                Math.toIntExact(learner.getId()),
                "ML_MODEL",
                "ONLINE",
                "sha256:curriculum",
                List.of(new MlCourseRecommendation(
                        dockerResource.getCatalogCourseId(),
                        dockerResource.getTitle(),
                        "Coursera",
                        Math.toIntExact(kubernetes.getId()),
                        8,
                        "BEGINNER",
                        0.93,
                        List.of(docker.getName(), kubernetes.getName())))));

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMilestones").value(1))
                .andExpect(jsonPath("$.milestones[0].targetSkillId").value(kubernetes.getId()))
                .andExpect(jsonPath("$.milestones[0].targetSkillName").value(kubernetes.getName()));
    }

    @Test
    void generate_whenTwoCoursesCoverDifferentCompetenciesUnderOneName_shouldKeepBothMilestones()
            throws Exception {
        when(mlInferenceClient.recommendLearningPath(any())).thenAnswer(invocation -> new MlLearningPathResponse(
                Math.toIntExact(learner.getId()),
                "ML_MODEL",
                "ONLINE",
                "sha256:curriculum",
                List.of(
                        new MlCourseRecommendation(
                                kubernetesResource.getCatalogCourseId(),
                                kubernetesResource.getTitle(),
                                "Udemy",
                                Math.toIntExact(kubernetes.getId()),
                                12,
                                "ADVANCED",
                                0.71,
                                List.of("Containers")),
                        new MlCourseRecommendation(
                                dockerResource.getCatalogCourseId(),
                                dockerResource.getTitle(),
                                "Coursera",
                                Math.toIntExact(docker.getId()),
                                8,
                                "BEGINNER",
                                0.93,
                                List.of("Containers")))));

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMilestones").value(2))
                .andExpect(jsonPath("$.milestones[0].targetSkillId").value(docker.getId()))
                .andExpect(jsonPath("$.milestones[1].targetSkillId").value(kubernetes.getId()));
    }

    @Test
    void generate_whenPreviousCurriculumCompletedAnotherResourceWithTheSameTitle_shouldNotCarryCompletion()
            throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        LearningCurriculum previous = storedCurriculum();
        Long dockerMilestoneId = previous.getMilestones().stream()
                .filter(milestone -> milestone.getResourceId().equals(dockerResource.getId()))
                .findFirst()
                .orElseThrow()
                .getId();
        mockMvc.perform(put(ENDPOINT + "/milestones/" + dockerMilestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk());

        LearningResource sameTitleOtherResource = learningResourceRepository.saveAndFlush(resource(
                dockerResource.getTitle(),
                "https://internal.skillgap.io/docker-rewrite-" + UUID.randomUUID(),
                "Internal",
                ResourceDifficulty.BEGINNER,
                ResourceAccessType.OPEN_ACCESS,
                6,
                docker));
        when(mlInferenceClient.recommendLearningPath(any())).thenAnswer(invocation -> new MlLearningPathResponse(
                Math.toIntExact(learner.getId()),
                "ML_MODEL",
                "ONLINE",
                "sha256:curriculum",
                List.of(new MlCourseRecommendation(
                        sameTitleOtherResource.getCatalogCourseId(),
                        sameTitleOtherResource.getTitle(),
                        "Internal",
                        Math.toIntExact(docker.getId()),
                        6,
                        "BEGINNER",
                        0.93,
                        List.of(docker.getName())))));

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMilestones").value(1))
                .andExpect(jsonPath("$.milestones[0].resourceId").value(sameTitleOtherResource.getId()))
                .andExpect(jsonPath("$.milestones[0].completed").value(false))
                .andExpect(jsonPath("$.completedMilestones").value(0));
    }

    @Test
    void endpoints_whenCallerIsNotALearner_shouldBeForbidden() throws Exception {
        mockMvc.perform(get(ENDPOINT + "/active")
                        .header(HttpHeaders.AUTHORIZATION, token(admin)))
                .andExpect(status().isForbidden());
    }

    @Test
    void active_whenLearnerHasNoTargetProfession_shouldReturn409() throws Exception {
        UserAccount learnerWithoutTarget = userAccountRepository.saveAndFlush(new UserAccount(
                "curriculum-notarget-" + UUID.randomUUID() + "@skillgap.io",
                "secret-pass-4",
                "No Target Learner",
                UserRole.LEARNER));

        mockMvc.perform(get(ENDPOINT + "/active")
                        .header(HttpHeaders.AUTHORIZATION, token(learnerWithoutTarget)))
                .andExpect(status().isConflict());
    }

    @Test
    void updateMilestone_whenRequestIsInvalid_shouldReturn400() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(GENERATE_BODY))
                .andExpect(status().isOk());

        Long milestoneId = storedCurriculum().getMilestones().get(0).getId();

        mockMvc.perform(put(ENDPOINT + "/milestones/" + milestoneId)
                        .header(HttpHeaders.AUTHORIZATION, token(learner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void requirementRepository_shouldExposeBothCompetenciesOfTheFixtureJob() {
        assertThat(requirementRepository.findByJobIdAndSkillActiveTrue(job.getId())).hasSize(2);
    }
}
