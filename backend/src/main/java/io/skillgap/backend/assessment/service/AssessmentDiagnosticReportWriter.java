package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssessmentDiagnosticReportWriter {

    private final AssessmentDiagnosticReportRepository reportRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AssessmentDiagnosticReport save(AssessmentDiagnosticReport report) {
        return reportRepository.saveAndFlush(report);
    }
}
