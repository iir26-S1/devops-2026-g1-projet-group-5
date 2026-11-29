package io.skillgap.backend.assessment.mapper;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.CompetencyDiagnosticResult;
import io.skillgap.backend.assessment.domain.RecommendationProvenance;
import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import io.skillgap.backend.assessment.web.dto.DiagnosticProvenance;
import io.skillgap.backend.assessment.web.dto.SkillScore;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AssessmentResultMapper {

    AssessmentResultResponse toResponse(AssessmentDiagnosticReport report);

    DiagnosticProvenance toDiagnosticProvenance(RecommendationProvenance provenance);

    SkillScore toSkillScore(CompetencyDiagnosticResult result);
}
