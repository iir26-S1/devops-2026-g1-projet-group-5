package io.skillgap.backend.recommendation.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.dto.MlCourseRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlPrioritySkillLevel;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import io.skillgap.backend.recommendation.web.dto.LearningPathRequest;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendedCourseResponse;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningPathService {

    private final UserAccountRepository userAccountRepository;
    private final RequirementRepository requirementRepository;
    private final MlInferenceClient mlInferenceClient;
    private final SkillLevelProvider skillLevelProvider;

    @Transactional(readOnly = true)
    public LearningPathResponse recommend(String subject, LearningPathRequest request) {
        UserAccount learner = resolveLearner(subject);

        Long targetJobId = learner.getTargetJobId();
        if (targetJobId == null) {
            throw new LearnerProfileIncompleteException(
                    "Learner " + learner.getId() + " has no target job; one must be selected first");
        }

        List<JobSkillRequirement> requirements =
                requirementRepository.findByJobIdAndSkillActiveTrue(targetJobId);
        if (requirements.isEmpty()) {
            throw new LearnerProfileIncompleteException(
                    "Target job " + targetJobId + " has no active skill requirements");
        }

        List<AssessedSkillLevel> assessed = skillLevelProvider.assessedLevels(learner.getId());
        if (assessed.isEmpty()) {
            throw new SkillAssessmentIncompleteException(
                    "No assessed skill levels exist for learner " + learner.getId()
                            + "; an assessment must be completed before a learning path can be recommended");
        }

        List<MlPrioritySkillLevel> deficits = buildDeficitPriorities(learner.getId(), assessed, requirements);

        List<Long> acquiredSkillIds = skillLevelProvider.acquiredSkillIds(learner.getId());

        MlLearningPathRequest mlRequest = new MlLearningPathRequest(
                learner.getId().intValue(),
                deficits,
                acquiredSkillIds.stream().sorted().distinct().map(Long::intValue).toList(),
                request.maxRecommendations());

        MlLearningPathResponse mlResponse = mlInferenceClient.recommendLearningPath(mlRequest);

        return new LearningPathResponse(
                learner.getId(),
                mlResponse.recommendationSource(),
                mlResponse.modelStatus(),
                mlResponse.modelVersion(),
                toRecommendedCourses(mlResponse.recommendations()));
    }

    private UserAccount resolveLearner(String subject) {
        long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException exception) {
            throw new AuthenticationFailedException();
        }
        return userAccountRepository.findById(userId)
                .orElseThrow(AuthenticationFailedException::new);
    }

    /**
     * Builds the priority list the model scores.
     *
     * <p>{@code currentLevel} comes from the assessment; {@code targetLevel} comes from the job
     * requirement, which is the business source of truth. A target level reported by the provider is
     * never substituted for it. Skills already at or above the requirement are excluded because they
     * carry no deficit, and a learner with nothing left to close gets an explicit conflict rather than
     * fabricated recommendations.
     */
    private List<MlPrioritySkillLevel> buildDeficitPriorities(
            long learnerId,
            List<AssessedSkillLevel> assessed,
            List<JobSkillRequirement> requirements
    ) {
        Map<Long, Integer> requiredTargetLevels = requirements.stream()
                .collect(Collectors.toMap(
                        requirement -> requirement.getSkill().getId(),
                        JobSkillRequirement::getTargetLevel));

        Map<Long, AssessedSkillLevel> unique = assessed.stream()
                .collect(Collectors.toMap(
                        AssessedSkillLevel::skillId,
                        Function.identity(),
                        (first, duplicate) -> {
                            throw new SkillAssessmentIncompleteException(
                                    "Duplicate assessed skill " + duplicate.skillId() + " for a single learner");
                        }));

        Set<Long> outsideTargetJob = new LinkedHashSet<>();
        List<MlPrioritySkillLevel> deficits = new java.util.ArrayList<>();
        List<Long> satisfied = new java.util.ArrayList<>();

        for (AssessedSkillLevel level : unique.values()) {
            Integer requiredTargetLevel = requiredTargetLevels.get(level.skillId());
            if (requiredTargetLevel == null) {
                outsideTargetJob.add(level.skillId());
                continue;
            }
            if (level.currentLevel() < requiredTargetLevel) {
                deficits.add(new MlPrioritySkillLevel(
                        Math.toIntExact(level.skillId()), level.currentLevel(), requiredTargetLevel));
            } else {
                satisfied.add(level.skillId());
            }
        }

        if (!outsideTargetJob.isEmpty()) {
            throw new SkillAssessmentIncompleteException(
                    "Assessed skills " + outsideTargetJob + " of learner " + learnerId
                            + " are not requirements of the learner's target job; the assessment does not"
                            + " match the selected profession");
        }

        if (deficits.isEmpty()) {
            throw new NoSkillDeficitException(learnerId, satisfied.stream().sorted().toList());
        }

        return deficits.stream()
                .sorted(Comparator.comparingInt(MlPrioritySkillLevel::skillId))
                .toList();
    }

    private List<RecommendedCourseResponse> toRecommendedCourses(List<MlCourseRecommendation> recommendations) {
        if (recommendations == null) {
            log.error("ML service returned a null recommendations list");
            return List.of();
        }
        return recommendations.stream()
                .map(course -> new RecommendedCourseResponse(
                        course.courseId(),
                        course.title(),
                        course.provider(),
                        course.targetSkillId() == null ? null : course.targetSkillId().longValue(),
                        course.estimatedHours(),
                        course.difficulty(),
                        course.confidenceScore()))
                .toList();
    }
}
