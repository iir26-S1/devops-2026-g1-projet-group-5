package io.skillgap.backend.assessment.mapper;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.CompetencyDiagnosticResult;
import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import io.skillgap.backend.assessment.web.dto.SkillScore;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AssessmentResultMapper {

    @Mapping(target = "provenance", ignore = true)
    AssessmentResultResponse toResponse(AssessmentDiagnosticReport report);

    SkillScore toSkillScore(CompetencyDiagnosticResult result);
}
