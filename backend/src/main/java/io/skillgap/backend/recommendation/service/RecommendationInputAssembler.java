package io.skillgap.backend.recommendation.service;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.common.error.InactiveResourceException;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.recommendation.client.dto.MlCandidateSkill;
import io.skillgap.backend.recommendation.client.dto.MlResourceCandidate;
import io.skillgap.backend.recommendation.client.dto.MlSkillAssessment;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RecommendationInputAssembler {

    private final JobRepository jobs;
    private final RequirementRepository requirements;
    private final LearningResourceCatalogReader catalog;

    @Transactional(readOnly = true)
    public RecommendationInputs assemble(Long targetJobId, Map<Long, Integer> observedLevels) {
        Job job = jobs.findById(targetJobId)
                .orElseThrow(() -> new RecommendationTargetNotFoundException(
                        "Profession not found: " + targetJobId));
        if (!job.isActive()) {
            throw new InactiveResourceException(
                    "Profession is inactive and cannot be used for recommendations");
        }

        List<JobSkillRequirement> required = requirements.findByJobIdAndSkillActiveTrue(targetJobId);
        if (required.isEmpty()) {
            throw new InactiveResourceException(
                    "Profession has no active competency requirements: " + targetJobId);
        }

        Set<Long> requiredSkillIds = required.stream()
                .map(requirement -> requirement.getSkill().getId())
                .collect(Collectors.toCollection(HashSet::new));
        Set<Long> unknown = new HashSet<>(observedLevels.keySet());
        unknown.removeAll(requiredSkillIds);
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException(
                    "Observed levels reference competencies outside the target profession: " + unknown);
        }

        List<MlSkillAssessment> assessments = required.stream()
                .map(requirement -> {
                    Skill skill = requirement.getSkill();
                    return new MlSkillAssessment(
                            skill.getId(),
                            skill.getName(),
                            observedLevels.getOrDefault(skill.getId(), 1),
                            requirement.getTargetLevel()
                    );
                })
                .toList();

        Map<Long, String> skillNames = new LinkedHashMap<>();
        required.forEach(requirement -> {
            Skill skill = requirement.getSkill();
            skillNames.put(skill.getId(), skill.getName());
        });

        return new RecommendationInputs(
                job.getId(),
                assessments,
                skillNames,
                toResourceCandidates(catalog.activeResources())
        );
    }

    public List<MlResourceCandidate> toResourceCandidates(List<LearningResource> resources) {
        return resources.stream()
                .map(this::toResourceCandidate)
                .toList();
    }

    private MlResourceCandidate toResourceCandidate(LearningResource resource) {
        return new MlResourceCandidate(
                resource.getId(),
                resource.getTitle(),
                resource.getProvider(),
                resource.getUrl(),
                resource.getDescription(),
                resource.getType().name(),
                resource.getDifficulty().name(),
                resource.getLanguage(),
                resource.getAccessType().name(),
                resource.getEstimatedHours(),
                resource.getSkills().stream()
                        .map(skill -> new MlCandidateSkill(skill.getId(), skill.getName()))
                        .sorted((left, right) -> Long.compare(left.skillId(), right.skillId()))
                        .toList()
        );
    }

    public record RecommendationInputs(
            Long targetJobId,
            List<MlSkillAssessment> assessments,
            Map<Long, String> skillNames,
            List<MlResourceCandidate> resourceCandidates
    ) {
    }
}