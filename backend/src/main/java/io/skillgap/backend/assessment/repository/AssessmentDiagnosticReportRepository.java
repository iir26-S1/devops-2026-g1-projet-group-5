package io.skillgap.backend.assessment.repository;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.service.AssessmentDiagnosticReportSummary;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentDiagnosticReportRepository
        extends JpaRepository<AssessmentDiagnosticReport, Long> {

    @EntityGraph(attributePaths = "skillScores")
    Optional<AssessmentDiagnosticReport> findByAssessmentId(Long assessmentId);

    @EntityGraph(attributePaths = "skillScores")
    Optional<AssessmentDiagnosticReport> findByAssessmentIdAndLearnerId(
            Long assessmentId,
            Long learnerId
    );

    long countByLearnerId(Long learnerId);

    @Query("""
        select new io.skillgap.backend.assessment.service.AssessmentDiagnosticReportSummary(
            report.assessmentId,
            report.targetJobId,
            report.targetJobTitle,
            report.completedAt,
            report.questionCount,
            report.overallScorePercent,
            report.overallReadinessIndex,
            report.criticalGapsCount,
            report.moderateGapsCount,
            report.metBenchmarksCount
        )
        from AssessmentDiagnosticReport report
        where report.learnerId = :learnerId
        order by report.completedAt desc, report.assessmentId desc
        """)
    List<AssessmentDiagnosticReportSummary> findSummariesByLearnerId(
            @Param("learnerId") Long learnerId,
            Pageable pageable
    );

    @Query("""
        select report.overallReadinessIndex
        from AssessmentDiagnosticReport report
        where report.learnerId = :learnerId
          and report.targetJobId = :targetJobId
          and report.assessmentId <> :excludedAssessmentId
        order by report.completedAt desc, report.assessmentId desc
        """)
    List<BigDecimal> findPreviousReadinessIndexes(
            @Param("learnerId") Long learnerId,
            @Param("targetJobId") Long targetJobId,
            @Param("excludedAssessmentId") Long excludedAssessmentId,
            Pageable pageable
    );
}
