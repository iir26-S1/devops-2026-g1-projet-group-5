package io.skillgap.backend.assessment.mapper;

import io.skillgap.backend.assessment.domain.AssessmentSession;
import io.skillgap.backend.assessment.domain.AssessmentSessionQuestion;
import io.skillgap.backend.assessment.web.dto.ActiveAssessmentSessionResponse;
import io.skillgap.backend.assessment.web.dto.AssessmentQuestionItem;
import io.skillgap.backend.assessment.web.dto.AssessmentQuestionOption;
import io.skillgap.backend.assessment.web.dto.AssessmentSessionResponse;
import java.util.List;
import java.util.stream.IntStream;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssessmentSessionMapper {

    @Mapping(source = "id", target = "assessmentId")
    @Mapping(source = "targetJobId", target = "jobId")
    AssessmentSessionResponse toResponse(AssessmentSession session);

    @Mapping(source = "questionId", target = "id")
    @Mapping(target = "options", expression = "java(toOptions(question.getOptions()))")
    @Mapping(target = "selectedOptionIds", expression = "java(question.getSelectedOptionIndexes())")
    AssessmentQuestionItem toQuestionItem(AssessmentSessionQuestion question);

    default ActiveAssessmentSessionResponse toActiveResponse(AssessmentSession session) {
        return new ActiveAssessmentSessionResponse(
                session.getId(),
                session.getTargetJobId(),
                session.getTargetJobTitle(),
                session.getStartedAt(),
                session.getQuestionBudget(),
                session.getAnsweredQuestionCount()
        );
    }

    default List<AssessmentQuestionOption> toOptions(List<String> options) {
        return IntStream.range(0, options.size())
                .mapToObj(index -> new AssessmentQuestionOption(index, options.get(index)))
                .toList();
    }
}
