package io.skillgap.backend.learningpath.mapper;

import io.skillgap.backend.learningpath.domain.CurriculumMilestone;
import io.skillgap.backend.learningpath.domain.LearningCurriculum;
import io.skillgap.backend.learningpath.web.dto.CurriculumMilestoneResponse;
import io.skillgap.backend.learningpath.web.dto.LearningCurriculumResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LearningCurriculumMapper {

    @Mapping(source = "id", target = "curriculumId")
    @Mapping(source = "completedMilestoneCount", target = "completedMilestones")
    @Mapping(source = "totalMilestoneCount", target = "totalMilestones")
    @Mapping(target = "milestones", expression = "java(toMilestoneResponses(curriculum.getMilestones()))")
    LearningCurriculumResponse toResponse(LearningCurriculum curriculum);

    @Mapping(source = "id", target = "milestoneId")
    @Mapping(source = "position", target = "order")
    CurriculumMilestoneResponse toMilestoneResponse(CurriculumMilestone milestone);

    default List<CurriculumMilestoneResponse> toMilestoneResponses(List<CurriculumMilestone> milestones) {
        return milestones.stream().map(this::toMilestoneResponse).toList();
    }
}
