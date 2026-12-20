package io.skillgap.backend.assessment.repository;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentDiagnosticReportRepository
        extends JpaRepository<AssessmentDiagnosticReport, Long> {

    @EntityGraph(attributePaths = "skillScores")
    Optional<AssessmentDiagnosticReport> findByAssessmentId(Long assessmentId);

    @EntityGraph(attributePaths = "skillScores")
    Optional<AssessmentDiagnosticReport> findByAssessmentIdAndLearnerId(
            Long assessmentId,
            Long learnerId
    );

    @EntityGraph(attributePaths = "skillScores")
    Optional<AssessmentDiagnosticReport> findFirstByLearnerIdOrderByCompletedAtDesc(Long learnerId);

    @EntityGraph(attributePaths = "skillScores")
    List<AssessmentDiagnosticReport> findByLearnerIdOrderByCompletedAtDesc(Long learnerId);
}
