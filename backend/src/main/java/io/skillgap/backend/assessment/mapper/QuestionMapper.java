package io.skillgap.backend.assessment.mapper;

import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.web.dto.AdminQuestionResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    @Mapping(source = "skill.id", target = "skillId")
    AdminQuestionResponse toResponse(Question question);

    List<AdminQuestionResponse> toResponses(List<Question> questions);
}
