package io.skillgap.backend.recommendation.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlCourseRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlPriorityGapItem;
import io.skillgap.backend.recommendation.client.dto.MlPrioritySkillLevel;
import io.skillgap.backend.recommendation.client.dto.MlSkillInput;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        deficits = prioritizeWithGapPrediction(learner.getId(), targetJobId, deficits, requirements);

        List<Long> acquiredSkillIds = skillLevelProvider.acquiredSkillIds(learner.getId());
        Map<Long, String> skillNames = requirements.stream().collect(Collectors.toMap(
                requirement -> requirement.getSkill().getId(), requirement -> requirement.getSkill().getName()));
        if (!skillNames.keySet().containsAll(acquiredSkillIds)) {
            throw new SkillAssessmentIncompleteException("Acquired skills do not match the target job");
        }

        MlLearningPathRequest mlRequest = new MlLearningPathRequest(
                learner.getId().intValue(),
                deficits,
                acquiredSkillIds.stream().distinct().map(skillNames::get).sorted().toList(),
                request.maxRecommendations());

        MlLearningPathResponse mlResponse = mlInferenceClient.recommendLearningPath(mlRequest);
        if (mlResponse == null || !"ML_MODEL".equals(mlResponse.recommendationSource())
                || !"ONLINE".equals(mlResponse.modelStatus())
                || mlResponse.modelVersion() == null || mlResponse.modelVersion().isBlank()
                || mlResponse.recommendations() == null) {
            throw new MlServiceUnavailableException("ML service returned an invalid recommendation response");
        }

        return new LearningPathResponse(
                learner.getId(),
                mlResponse.recommendationSource(),
                mlResponse.modelStatus(),
                mlResponse.modelVersion(),
                toRecommendedCourses(mlResponse.recommendations()));
    }

    private List<MlPrioritySkillLevel> prioritizeWithGapPrediction(
            long learnerId,
            long targetJobId,
            List<MlPrioritySkillLevel> deficits,
            List<JobSkillRequirement> requirements
    ) {
        Map<Long, String> skillNames = requirements.stream().collect(Collectors.toMap(
                requirement -> requirement.getSkill().getId(),
                requirement -> requirement.getSkill().getName()));
        List<MlSkillInput> assessments = deficits.stream()
                .map(deficit -> new MlSkillInput(
                        deficit.skillId(),
                        skillNames.get(deficit.skillId().longValue()),
                        deficit.currentLevel() * 20.0,
                        deficit.targetLevel() * 20.0))
                .toList();

        MlGapPredictionResponse prediction = mlInferenceClient.predictGaps(new MlGapPredictionRequest(
                Math.toIntExact(learnerId),
                Math.toIntExact(targetJobId),
                assessments));
        Map<Integer, Double> gapScores = prediction.priorityGaps() == null
                ? Map.of()
                : prediction.priorityGaps().stream()
                        .filter(gap -> gap.skillId() != null && gap.gapScore() != null)
                        .collect(Collectors.toMap(
                                MlPriorityGapItem::skillId,
                                MlPriorityGapItem::gapScore,
                                Math::max));

        return deficits.stream()
                .sorted(Comparator
                        .comparingDouble((MlPrioritySkillLevel deficit) ->
                                gapScores.getOrDefault(deficit.skillId(), 0.0))
                        .reversed()
                        .thenComparingInt(MlPrioritySkillLevel::skillId))
                .toList();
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
        Map<Long, String> requiredSkillNames = requirements.stream()
                .collect(Collectors.toMap(requirement -> requirement.getSkill().getId(),
                        requirement -> requirement.getSkill().getName()));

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
                        Math.toIntExact(level.skillId()), requiredSkillNames.get(level.skillId()),
                        level.currentLevel(), requiredTargetLevel));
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

        Set<Long> missingSkills = new LinkedHashSet<>(requiredTargetLevels.keySet());
        missingSkills.removeAll(unique.keySet());
        if (!missingSkills.isEmpty()) {
            throw new SkillAssessmentIncompleteException(
                    "Missing assessed skills " + missingSkills + " for learner " + learnerId);
        }

        if (deficits.isEmpty()) {
            throw new NoSkillDeficitException(learnerId, satisfied.stream().sorted().toList());
        }

        return deficits.stream()
                .sorted(Comparator.comparingInt(MlPrioritySkillLevel::skillId))
                .toList();
    }

    private List<RecommendedCourseResponse> toRecommendedCourses(List<MlCourseRecommendation> recommendations) {
        return recommendations.stream()
                .map(course -> new RecommendedCourseResponse(
                        course.courseId(),
                        course.title(),
                        course.provider(),
                        course.targetSkillId() == null ? null : course.targetSkillId().longValue(),
                        course.estimatedHours(),
                        course.difficulty(),
                        course.confidenceScore(),
                        course.targetSkills() == null ? List.of() : List.copyOf(course.targetSkills())))
                .toList();
    }
}
