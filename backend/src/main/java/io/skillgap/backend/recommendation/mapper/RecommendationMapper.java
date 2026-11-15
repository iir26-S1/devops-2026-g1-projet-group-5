package io.skillgap.backend.recommendation.mapper;

import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlModuleRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlPriorityGap;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendedGap;
import io.skillgap.backend.recommendation.web.dto.RecommendedModule;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RecommendationMapper {

    @Mapping(target = "targetJobId", source = "path.targetJobId")
    @Mapping(target = "recommendationSource", source = "path.recommendationSource")
    @Mapping(target = "modelStatus", source = "path.modelStatus")
    @Mapping(target = "modelVersion", source = "path.modelVersion")
    @Mapping(
            target = "confidenceScore",
            expression = "java(topConfidence(path.recommendations()))"
    )
    @Mapping(target = "generatedAt", source = "path.generatedAt")
    @Mapping(target = "overallReadinessIndex", source = "prediction.overallReadinessIndex")
    @Mapping(target = "gaps", expression = "java(toGaps(prediction.priorityGaps()))")
    @Mapping(
            target = "recommendations",
            expression = "java(toModules(path.recommendations(), severityBySkill(prediction.priorityGaps())))"
    )
    LearningPathResponse toResponse(
            Long targetJobId,
            MlGapPredictionResponse prediction,
            MlLearningPathResponse path
    );

    default List<RecommendedGap> toGaps(List<MlPriorityGap> gaps) {
        if (gaps == null) {
            return List.of();
        }
        return gaps.stream()
                .map(gap -> new RecommendedGap(
                        gap.skillId(),
                        gap.skillName(),
                        gap.currentLevel(),
                        gap.targetLevel(),
                        gap.deficit(),
                        gap.severity()
                ))
                .toList();
    }

    default Map<Long, String> severityBySkill(List<MlPriorityGap> gaps) {
        Map<Long, String> severities = new LinkedHashMap<>();
        if (gaps != null) {
            gaps.forEach(gap -> severities.put(gap.skillId(), gap.severity()));
        }
        return severities;
    }

    /**
     * Response-level confidence is the confidence of the highest-ranked module,
     * because the modules are ordered by descending confidence. An empty
     * recommendation list yields 0.0 rather than an arbitrary constant.
     */
    default double topConfidence(List<MlModuleRecommendation> modules) {
        if (modules == null || modules.isEmpty()) {
            return 0.0;
        }
        return modules.stream()
                .mapToDouble(MlModuleRecommendation::confidenceScore)
                .max()
                .orElse(0.0);
    }

    default List<RecommendedModule> toModules(
            List<MlModuleRecommendation> modules,
            Map<Long, String> severityBySkill
    ) {
        if (modules == null) {
            return List.of();
        }
        return modules.stream()
                .map(module -> new RecommendedModule(
                        module.resourceId(),
                        module.title(),
                        module.provider(),
                        module.url(),
                        ResourceType.valueOf(module.resourceType()),
                        ResourceDifficulty.valueOf(module.difficulty()),
                        module.language(),
                        ResourceAccessType.valueOf(module.accessType()),
                        module.targetSkillId(),
                        module.targetSkillName(),
                        module.estimatedHours(),
                        severityBySkill.get(module.targetSkillId()),
                        module.relevanceScore(),
                        module.confidenceScore(),
                        module.justification()
                ))
                .toList();
    }
}