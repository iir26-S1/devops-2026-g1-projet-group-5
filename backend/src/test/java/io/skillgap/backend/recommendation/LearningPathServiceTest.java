package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlCourseRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlPrioritySkillLevel;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import io.skillgap.backend.recommendation.service.LearnerProfileIncompleteException;
import io.skillgap.backend.recommendation.service.LearningPathService;
import io.skillgap.backend.recommendation.service.NoSkillDeficitException;
import io.skillgap.backend.recommendation.service.SkillAssessmentIncompleteException;
import io.skillgap.backend.recommendation.web.dto.LearningPathRequest;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LearningPathServiceTest {

    private static final long SKILL_IN_JOB = 1L;
    private static final long SKILL_NOT_IN_JOB = 99L;
    private static final long LEARNER_ID = 7L;
    private static final long JOB_ID = 3L;
    private static final int REQUIRED_TARGET_LEVEL = 4;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private RequirementRepository requirementRepository;

    @Mock
    private MlInferenceClient mlInferenceClient;

    @Mock
    private SkillLevelProvider skillLevelProvider;

    private LearningPathService service;

    private UserAccount learnerWithJob;
    private UserAccount learnerWithoutJob;
    private Job job;
    private Skill skillInJob;
    private Skill skillNotInJob;

    @BeforeEach
    void setUp() {
        service = new LearningPathService(
                userAccountRepository, requirementRepository, mlInferenceClient, skillLevelProvider);

        job = new Job("DevOps Engineer", "Builds and runs platforms", "Cloud");
        ReflectionTestUtils.setField(job, "id", JOB_ID);

        skillInJob = new Skill("Kubernetes", "Cloud", "Container orchestration");
        ReflectionTestUtils.setField(skillInJob, "id", SKILL_IN_JOB);

        skillNotInJob = new Skill("Cobol", "Legacy", "Mainframe language");
        ReflectionTestUtils.setField(skillNotInJob, "id", SKILL_NOT_IN_JOB);

        learnerWithJob = new UserAccount("learner@skillgap.io", "hash", "Learner One", UserRole.LEARNER);
        ReflectionTestUtils.setField(learnerWithJob, "id", LEARNER_ID);
        learnerWithJob.selectTargetJob(job);

        learnerWithoutJob = new UserAccount("noprofile@skillgap.io", "hash", "Learner Two", UserRole.LEARNER);
        ReflectionTestUtils.setField(learnerWithoutJob, "id", 8L);

        lenient().when(mlInferenceClient.predictGaps(any())).thenReturn(new MlGapPredictionResponse(
                Math.toIntExact(LEARNER_ID), Math.toIntExact(JOB_ID), 0.5, List.of()));
    }

    private LearningPathRequest request() {
        return new LearningPathRequest(3);
    }

    private MlLearningPathResponse okResponse() {
        return new MlLearningPathResponse(
                Math.toIntExact(LEARNER_ID), "ML_MODEL", "ONLINE", "sha256:d0aed7c64e68", List.of());
    }

    private void givenRequirements(long... skillIds) {
        List<JobSkillRequirement> requirements = new ArrayList<>();
        for (long id : skillIds) {
            Skill skill = id == SKILL_IN_JOB ? skillInJob : skillNotInJob;
            requirements.add(new JobSkillRequirement(job, skill, REQUIRED_TARGET_LEVEL));
        }
        when(requirementRepository.findByJobIdAndSkillActiveTrue(JOB_ID)).thenReturn(requirements);
    }

    private void givenRequirementWithTargetLevel(Skill skill, int targetLevel) {
        when(requirementRepository.findByJobIdAndSkillActiveTrue(JOB_ID))
                .thenReturn(List.of(new JobSkillRequirement(job, skill, targetLevel)));
    }

    private void givenLearner() {
        when(userAccountRepository.findById(LEARNER_ID)).thenReturn(Optional.of(learnerWithJob));
    }

    @Test
    void usesAssessedLevelsFromTheProviderNotFromTheRequest() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 2, 4)));
        when(skillLevelProvider.acquiredSkillIds(LEARNER_ID)).thenReturn(List.of(SKILL_IN_JOB));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse());

        service.recommend(String.valueOf(LEARNER_ID), request());

        ArgumentCaptor<MlLearningPathRequest> captor = ArgumentCaptor.forClass(MlLearningPathRequest.class);
        verify(mlInferenceClient).recommendLearningPath(captor.capture());
        MlLearningPathRequest sent = captor.getValue();

        assertThat(sent.learnerId()).isEqualTo((int) LEARNER_ID);
        assertThat(sent.prioritySkills()).hasSize(1);
        assertThat(sent.prioritySkills().getFirst().skillId()).isEqualTo((int) SKILL_IN_JOB);
        assertThat(sent.prioritySkills().getFirst().currentLevel()).isEqualTo(2);
        assertThat(sent.prioritySkills().getFirst().targetLevel()).isEqualTo(4);
        assertThat(sent.learnerSkills()).containsExactly("Kubernetes");
        assertThat(sent.prioritySkills().getFirst().skillName()).isEqualTo("Kubernetes");
        assertThat(sent.maxRecommendations()).isEqualTo(3);
    }

    @Test
    void refusesPartialAssessmentEvenWhenAssessedSkillsMeetTargets() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB, SKILL_NOT_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 4, 4)));

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(SkillAssessmentIncompleteException.class)
                .hasMessageContaining("Missing assessed skills")
                .hasMessageContaining(String.valueOf(SKILL_NOT_IN_JOB));
        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void refusesToRecommendWhenNoAssessmentExists() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(SkillAssessmentIncompleteException.class)
                .hasMessageContaining("No assessed skill levels");

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void refusesToRecommendWhenAssessmentDoesNotMatchTheTargetJob() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_NOT_IN_JOB, 2, 4)));

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(SkillAssessmentIncompleteException.class)
                .hasMessageContaining(String.valueOf(SKILL_NOT_IN_JOB));

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void refusesToRecommendWhenTargetJobHasNoRequirements() {
        givenLearner();
        givenRequirements();

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(LearnerProfileIncompleteException.class)
                .hasMessageContaining("no active skill requirements");

        verifyNoInteractions(skillLevelProvider);
        verifyNoInteractions(mlInferenceClient);
    }

    @Test
    void sortsAndDeduplicatesProviderSkillIdsDeterministically() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 1, 5)));
        when(skillLevelProvider.acquiredSkillIds(LEARNER_ID)).thenReturn(List.of(SKILL_IN_JOB, SKILL_IN_JOB));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse());

        service.recommend(String.valueOf(LEARNER_ID), new LearningPathRequest(1));

        ArgumentCaptor<MlLearningPathRequest> captor = ArgumentCaptor.forClass(MlLearningPathRequest.class);
        verify(mlInferenceClient).recommendLearningPath(captor.capture());
        assertThat(captor.getValue().learnerSkills()).containsExactly("Kubernetes");
    }

    @Test
    void duplicateAssessedSkillForOneLearnerFailsLoudly() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID)).thenReturn(List.of(
                new AssessedSkillLevel(SKILL_IN_JOB, 2, 4),
                new AssessedSkillLevel(SKILL_IN_JOB, 3, 5)));

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(SkillAssessmentIncompleteException.class)
                .hasMessageContaining("Duplicate assessed skill");

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void refusesToCallTheModelWhenLearnerHasNoTargetJob() {
        when(userAccountRepository.findById(8L)).thenReturn(Optional.of(learnerWithoutJob));

        assertThatThrownBy(() -> service.recommend("8", request()))
                .isInstanceOf(LearnerProfileIncompleteException.class);

        verifyNoInteractions(mlInferenceClient);
        verifyNoInteractions(requirementRepository);
        verifyNoInteractions(skillLevelProvider);
    }

    @Test
    void unknownSubjectFailsAuthentication() {
        when(userAccountRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recommend("404", request()))
                .isInstanceOf(AuthenticationFailedException.class);

        verifyNoInteractions(mlInferenceClient);
    }

    @Test
    void nonNumericSubjectFailsAuthentication() {
        assertThatThrownBy(() -> service.recommend("not-a-number", request()))
                .isInstanceOf(AuthenticationFailedException.class);

        verifyNoInteractions(userAccountRepository);
        verifyNoInteractions(mlInferenceClient);
    }

    @Test
    void propagatesMlUnavailabilityWithoutFallback() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 2, 4)));
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException("ML service could not be reached"));

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(MlServiceUnavailableException.class);
    }

    @Test
    void mapsProvenanceAndRecommendationsIntoTheResponse() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 2, 4)));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(new MlLearningPathResponse(
                Math.toIntExact(LEARNER_ID),
                "ML_MODEL",
                "ONLINE",
                "sha256:d0aed7c64e68",
                List.of(new MlCourseRecommendation(
                        "2", "DevOps Fundamentals", "Advancing Women in Tech", 1, 10, "BEGINNER", 0.6471,
                        List.of("Docker")))));

        LearningPathResponse response = service.recommend(String.valueOf(LEARNER_ID), request());

        assertThat(response.learnerId()).isEqualTo(LEARNER_ID);
        assertThat(response.recommendationSource()).isEqualTo("ML_MODEL");
        assertThat(response.modelStatus()).isEqualTo("ONLINE");
        assertThat(response.modelVersion()).isEqualTo("sha256:d0aed7c64e68");
        assertThat(response.recommendations()).hasSize(1);
        assertThat(response.recommendations().getFirst().provider()).isEqualTo("Advancing Women in Tech");
    }

    @Test
    void emptyRecommendationsStayEmptyRatherThanFabricatingCourses() {
        givenLearner();
        givenRequirements(SKILL_IN_JOB);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 2, 4)));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(new MlLearningPathResponse(
                Math.toIntExact(LEARNER_ID), "ML_MODEL", "UNAVAILABLE", "unavailable", List.of()));

        LearningPathResponse response = service.recommend(String.valueOf(LEARNER_ID), request());

        assertThat(response.recommendations()).isEmpty();
        assertThat(response.modelStatus()).isEqualTo("UNAVAILABLE");
    }

    @Test
    void targetLevelComesFromTheJobRequirementNotFromTheProvider() {
        givenLearner();
        givenRequirementWithTargetLevel(skillInJob, 3);
        // The provider claims target 5; the job requirement says 3 and must win.
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 1, 5)));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse());

        service.recommend(String.valueOf(LEARNER_ID), request());

        ArgumentCaptor<MlLearningPathRequest> captor = ArgumentCaptor.forClass(MlLearningPathRequest.class);
        verify(mlInferenceClient).recommendLearningPath(captor.capture());
        MlPrioritySkillLevel sent = captor.getValue().prioritySkills().getFirst();

        assertThat(sent.currentLevel()).isEqualTo(1);
        assertThat(sent.targetLevel()).isEqualTo(3);
        assertThat(sent.targetLevel()).isNotEqualTo(5);
    }

    @Test
    void currentLevelIsStillTakenFromTheAssessment() {
        givenLearner();
        givenRequirementWithTargetLevel(skillInJob, 5);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 2, 5)));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse());

        service.recommend(String.valueOf(LEARNER_ID), request());

        ArgumentCaptor<MlLearningPathRequest> captor = ArgumentCaptor.forClass(MlLearningPathRequest.class);
        verify(mlInferenceClient).recommendLearningPath(captor.capture());

        assertThat(captor.getValue().prioritySkills().getFirst().currentLevel()).isEqualTo(2);
    }

    @Test
    void skillAlreadyAtTargetLevelIsNotSentAsADeficit() {
        givenLearner();
        givenRequirementWithTargetLevel(skillInJob, 3);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 3, 3)));

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(NoSkillDeficitException.class)
                .hasMessageContaining("already reaches the target level");

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void skillAboveTargetLevelIsNotSentAsADeficit() {
        givenLearner();
        givenRequirementWithTargetLevel(skillInJob, 2);
        when(skillLevelProvider.assessedLevels(LEARNER_ID))
                .thenReturn(List.of(new AssessedSkillLevel(SKILL_IN_JOB, 5, 2)));

        assertThatThrownBy(() -> service.recommend(String.valueOf(LEARNER_ID), request()))
                .isInstanceOf(NoSkillDeficitException.class);

        verify(mlInferenceClient, never()).recommendLearningPath(any());
    }

    @Test
    void onlySkillsBelowTheirOwnTargetBecomePriorities() {
        Skill secondSkill = new Skill("Docker", "Cloud", "Containers");
        ReflectionTestUtils.setField(secondSkill, "id", 2L);
        when(requirementRepository.findByJobIdAndSkillActiveTrue(JOB_ID)).thenReturn(List.of(
                new JobSkillRequirement(job, skillInJob, 4),
                new JobSkillRequirement(job, secondSkill, 3)));

        givenLearner();
        when(skillLevelProvider.assessedLevels(LEARNER_ID)).thenReturn(List.of(
                new AssessedSkillLevel(SKILL_IN_JOB, 1, 4),
                new AssessedSkillLevel(2L, 3, 3)));
        when(mlInferenceClient.recommendLearningPath(any())).thenReturn(okResponse());

        service.recommend(String.valueOf(LEARNER_ID), request());

        ArgumentCaptor<MlLearningPathRequest> captor = ArgumentCaptor.forClass(MlLearningPathRequest.class);
        verify(mlInferenceClient).recommendLearningPath(captor.capture());
        List<MlPrioritySkillLevel> sent = captor.getValue().prioritySkills();

        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().skillId()).isEqualTo((int) SKILL_IN_JOB);
        assertThat(sent).extracting(MlPrioritySkillLevel::skillId).doesNotContain(2);
    }
}
