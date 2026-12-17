package io.skillgap.backend.learningpath.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.learningpath.domain.CurriculumMilestone;
import io.skillgap.backend.learningpath.domain.CurriculumStatus;
import io.skillgap.backend.learningpath.domain.LearningCurriculum;
import io.skillgap.backend.learningpath.domain.MilestoneAccessBadge;
import io.skillgap.backend.learningpath.mapper.LearningCurriculumMapper;
import io.skillgap.backend.learningpath.repository.CurriculumMilestoneRepository;
import io.skillgap.backend.learningpath.repository.LearningCurriculumRepository;
import io.skillgap.backend.learningpath.web.dto.LearningCurriculumResponse;
import io.skillgap.backend.learningpath.web.dto.MilestoneCompletionRequest;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import io.skillgap.backend.recommendation.service.LearnerProfileIncompleteException;
import io.skillgap.backend.recommendation.service.LearningPathService;
import io.skillgap.backend.recommendation.web.dto.LearningPathRequest;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendedCourseResponse;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningCurriculumService {

    private final UserAccountRepository userAccountRepository;
    private final RequirementRepository requirementRepository;
    private final LearningResourceRepository learningResourceRepository;
    private final LearningCurriculumRepository learningCurriculumRepository;
    private final CurriculumMilestoneRepository curriculumMilestoneRepository;
    private final LearningPathService learningPathService;
    private final SkillLevelProvider skillLevelProvider;
    private final LearningCurriculumMapper mapper;

    @Transactional
    public LearningCurriculumResponse generate(String subject, LearningPathRequest request) {
        UserAccount learner = resolveLearnerForUpdate(subject);
        Long targetJobId = learner.getTargetJobId();
        if (targetJobId == null) {
            throw new LearnerProfileIncompleteException(
                    "Learner " + learner.getId() + " has no target job; one must be selected first");
        }

        LearningPathResponse roadmap = learningPathService.recommend(subject, request);
        List<RecommendedCourseResponse> candidates = MilestoneSelection.selectedCandidates(roadmap);
        if (candidates.isEmpty()) {
            throw new CurriculumUnavailableException(
                    "The recommendation engine produced no course for the deficiencies of learner "
                            + learner.getId());
        }

        String targetJobTitle = requirementRepository.findByJobIdAndSkillActiveTrue(targetJobId).stream()
                .map(requirement -> requirement.getJob().getTitle())
                .findFirst()
                .orElseThrow(() -> new CurriculumUnavailableException(
                        "Target profession " + targetJobId + " has no active skill requirement"));

        List<CurriculumMilestone> milestones = buildMilestones(learner, targetJobId, candidates);

        LearningCurriculum previous = learningCurriculumRepository
                .findLockedByLearnerIdAndTargetJobIdAndStatus(
                        learner.getId(), targetJobId, CurriculumStatus.ACTIVE)
                .orElse(null);
        if (previous != null) {
            previous.supersede();
            learningCurriculumRepository.saveAndFlush(previous);
        }

        LearningCurriculum curriculum = LearningCurriculum.create(
                learner.getId(),
                targetJobId,
                targetJobTitle,
                Instant.now(),
                roadmap.recommendationSource(),
                roadmap.modelStatus(),
                roadmap.modelVersion());
        milestones.forEach(curriculum::addMilestone);
        LearningCurriculum stored = learningCurriculumRepository.save(curriculum);
        log.info("Stored learning curriculum {} with {} milestones for learner {}",
                stored.getId(), stored.getTotalMilestoneCount(), stored.getLearnerId());
        return mapper.toResponse(stored);
    }

    @Transactional(readOnly = true)
    public LearningCurriculumResponse active(String subject) {
        UserAccount learner = resolveLearner(subject);
        Long targetJobId = learner.getTargetJobId();
        if (targetJobId == null) {
            throw new LearnerProfileIncompleteException(
                    "Learner " + learner.getId() + " has no target job; one must be selected first");
        }
        return learningCurriculumRepository.findActive(learner.getId(), targetJobId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new CurriculumNotGeneratedException(learner.getId(), targetJobId));
    }

    @Transactional
    public LearningCurriculumResponse updateMilestoneCompletion(
            String subject,
            Long milestoneId,
            MilestoneCompletionRequest request
    ) {
        UserAccount learner = resolveLearnerForUpdate(subject);
        CurriculumMilestone milestone = curriculumMilestoneRepository.findWithCurriculumById(milestoneId)
                .orElseThrow(() -> notFound(milestoneId));
        LearningCurriculum curriculum = milestone.getCurriculum();
        if (!curriculum.getLearnerId().equals(learner.getId()) || curriculum.getStatus() != CurriculumStatus.ACTIVE) {
            throw notFound(milestoneId);
        }

        boolean completed = Boolean.TRUE.equals(request.completed());
        if (completed) {
            requireActiveResource(milestone);
        }
        milestone.recordCompletion(completed, Instant.now());
        return mapper.toResponse(learningCurriculumRepository.save(curriculum));
    }

    private List<CurriculumMilestone> buildMilestones(
            UserAccount learner,
            Long targetJobId,
            List<RecommendedCourseResponse> candidates
    ) {
        Map<Long, LearningResource> resources = resolveCatalogResources(candidates);
        Map<Long, Integer> observedLevels = skillLevelProvider.assessedLevels(learner.getId()).stream()
                .collect(Collectors.toMap(AssessedSkillLevel::skillId, AssessedSkillLevel::currentLevel,
                        (first, duplicate) -> first));
        Map<Long, JobSkillRequirement> requirements = requirementRepository
                .findByJobIdAndSkillActiveTrue(targetJobId).stream()
                .collect(Collectors.toMap(
                        requirement -> requirement.getSkill().getId(),
                        requirement -> requirement,
                        (first, duplicate) -> first));
        Map<Long, String> competencyNames = requirements.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getSkill().getName()));
        Map<Long, Instant> completionInstants = learningCurriculumRepository.findActive(learner.getId(), targetJobId)
                .map(previous -> previous.getMilestones().stream()
                        .filter(CurriculumMilestone::isCompleted)
                        .collect(Collectors.toMap(CurriculumMilestone::getResourceId,
                                CurriculumMilestone::getCompletedAt,
                                (first, second) -> first.isAfter(second) ? first : second)))
                .orElseGet(Map::of);

        List<RecommendedCourseResponse> ordered = new ArrayList<>(candidates);
        ordered.sort(MilestoneSelection.ordering());

        List<CurriculumMilestone> milestones = new ArrayList<>();
        int position = 1;
        for (RecommendedCourseResponse candidate : ordered) {
            LearningResource resource = resources.get(parseResourceId(candidate.courseId()));
            Long targetSkillId = MilestoneSelection.closedCompetencyId(candidate);
            JobSkillRequirement requirement = requirements.get(targetSkillId);
            if (requirement == null) {
                throw new CurriculumUnavailableException(
                        "Competency " + targetSkillId + " of recommended course " + candidate.courseId()
                                + " is not required by the learner's target profession");
            }
            int targetLevel = requirement.getTargetLevel();
            Instant completedAt = completionInstants.get(resource.getId());
            milestones.add(CurriculumMilestone.create(
                    position++,
                    resource.getId(),
                    resource.getTitle(),
                    resource.getProvider(),
                    resource.getUrl(),
                    MilestoneAccessBadge.from(resource.getAccessType()),
                    resource.getEstimatedHours(),
                    resource.getDifficulty(),
                    targetSkillId,
                    MilestoneSelection.closedCompetencyName(candidate, competencyNames),
                    observedLevels.get(targetSkillId),
                    targetLevel,
                    completedAt != null,
                    completedAt));
        }
        return milestones;
    }

    private Map<Long, LearningResource> resolveCatalogResources(List<RecommendedCourseResponse> candidates) {
        List<Long> resourceIds = candidates.stream()
                .map(candidate -> parseResourceId(candidate.courseId()))
                .distinct()
                .toList();
        Map<Long, LearningResource> resources = learningResourceRepository.findWithSkillsByIdIn(resourceIds).stream()
                .collect(Collectors.toMap(LearningResource::getId, resource -> resource));
        for (Long resourceId : resourceIds) {
            LearningResource resource = resources.get(resourceId);
            if (resource == null) {
                throw new CurriculumUnavailableException(
                        "The recommended course " + resourceId + " is missing from the learning resource catalog");
            }
            if (!resource.isActive()) {
                throw new CurriculumUnavailableException(
                        "The recommended course " + resourceId + " is archived in the learning resource catalog");
            }
        }
        for (RecommendedCourseResponse candidate : candidates) {
            LearningResource resource = resources.get(parseResourceId(candidate.courseId()));
            if (!resource.getTitle().equals(candidate.title()) || !resource.getProvider().equals(candidate.provider())) {
                throw new CurriculumUnavailableException(
                        "Recommended course " + candidate.courseId() + " does not match the learning resource catalog");
            }
        }
        return resources;
    }

    private void requireActiveResource(CurriculumMilestone milestone) {
        LearningResource resource = learningResourceRepository.findById(milestone.getResourceId())
                .orElseThrow(() -> new CurriculumUnavailableException(
                        "The learning resource " + milestone.getResourceId() + " of milestone "
                                + milestone.getId() + " no longer exists in the catalog"));
        if (!resource.isActive()) {
            throw MilestoneUnavailableException.archived(milestone.getId(), List.of(resource.getId()));
        }
    }

    private static Long parseResourceId(String courseId) {
        if (courseId == null || courseId.isBlank()) {
            throw new CurriculumUnavailableException(
                    "The recommendation engine returned a course without a catalog identifier");
        }
        try {
            return Long.valueOf(courseId.trim());
        } catch (NumberFormatException exception) {
            throw new CurriculumUnavailableException(
                    "The recommendation engine returned the non-numeric catalog identifier '" + courseId + "'",
                    exception);
        }
    }

    private static EntityNotFoundException notFound(Long milestoneId) {
        return new EntityNotFoundException(
                "No active curriculum milestone exists with identifier " + milestoneId + " for this learner");
    }

    private UserAccount resolveLearnerForUpdate(String subject) {
        long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException exception) {
            throw new AuthenticationFailedException();
        }
        return userAccountRepository.findForAssessmentStart(userId)
                .orElseThrow(AuthenticationFailedException::new);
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
}
