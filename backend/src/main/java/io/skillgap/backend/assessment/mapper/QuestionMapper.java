package io.skillgap.backend.assessment.mapper;

import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.web.dto.AdminQuestionResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    @Mapping(source = "skill.id", target = "skillId")
    AdminQuestionResponse toResponse(Question question);
}
