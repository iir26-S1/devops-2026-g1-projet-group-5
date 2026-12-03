package io.skillgap.backend.dashboard.mapper;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.mapper.AssessmentResultMapper;
import io.skillgap.backend.assessment.service.AssessmentDiagnosticReportSummary;
import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import io.skillgap.backend.dashboard.web.dto.DashboardAssessmentSummary;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = AssessmentResultMapper.class)
public interface LearnerDashboardMapper {

    AssessmentResultResponse toAssessmentResult(AssessmentDiagnosticReport report);

    DashboardAssessmentSummary toAssessmentSummary(AssessmentDiagnosticReportSummary summary);

    List<DashboardAssessmentSummary> toAssessmentSummaries(List<AssessmentDiagnosticReportSummary> summaries);
}
