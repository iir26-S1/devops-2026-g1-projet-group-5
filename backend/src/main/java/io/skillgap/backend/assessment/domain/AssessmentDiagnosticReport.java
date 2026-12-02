package io.skillgap.backend.assessment.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "assessment_diagnostic_reports")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssessmentDiagnosticReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assessment_id", nullable = false, unique = true)
    private Long assessmentId;

    @Column(name = "learner_id", nullable = false)
    private Long learnerId;

    @Column(name = "target_job_id", nullable = false)
    private Long targetJobId;

    @Column(name = "target_job_title", nullable = false, length = 200)
    private String targetJobTitle;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "overall_score_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal overallScorePercent;

    @Column(name = "overall_readiness_index", nullable = false, precision = 5, scale = 4)
    private BigDecimal overallReadinessIndex;

    @Column(name = "at_target_count", nullable = false)
    private int atTargetCount;

    @Column(name = "critical_gaps_count", nullable = false)
    private int criticalGapsCount;

    @Column(name = "moderate_gaps_count", nullable = false)
    private int moderateGapsCount;

    @Column(name = "met_benchmarks_count", nullable = false)
    private int metBenchmarksCount;

    @Embedded
    private RecommendationProvenance provenance;

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderColumn(name = "display_order")
    @Getter(AccessLevel.NONE)
    private List<CompetencyDiagnosticResult> skillScores = new ArrayList<>();

    public static AssessmentDiagnosticReport create(
            Long assessmentId,
            Long learnerId,
            Long targetJobId,
            String targetJobTitle,
            Instant completedAt,
            int questionCount,
            BigDecimal overallScorePercent,
            BigDecimal overallReadinessIndex,
            List<ScoredCompetency> competencies
    ) {
        validate(assessmentId, learnerId, targetJobId, targetJobTitle, completedAt, questionCount, competencies);

        AssessmentDiagnosticReport report = new AssessmentDiagnosticReport();
        report.assessmentId = assessmentId;
        report.learnerId = learnerId;
        report.targetJobId = targetJobId;
        report.targetJobTitle = targetJobTitle.trim();
        report.completedAt = completedAt;
        report.questionCount = questionCount;
        report.overallScorePercent = overallScorePercent;
        report.overallReadinessIndex = overallReadinessIndex;
        report.atTargetCount = (int) competencies.stream().filter(score -> score.gap() == 0).count();
        report.criticalGapsCount = countSeverity(competencies, DiagnosticGapSeverity.CRITICAL_GAP);
        report.moderateGapsCount = countSeverity(competencies, DiagnosticGapSeverity.MODERATE_GAP);
        report.metBenchmarksCount = countSeverity(competencies, DiagnosticGapSeverity.BENCHMARK_MET);
        competencies.forEach(competency -> report.skillScores.add(
                CompetencyDiagnosticResult.create(report, competency)
        ));
        return report;
    }

    public List<CompetencyDiagnosticResult> getSkillScores() {
        return List.copyOf(skillScores);
    }

    public void attachProvenance(RecommendationProvenance recommendationProvenance) {
        if (recommendationProvenance == null) {
            throw new IllegalArgumentException("Recommendation provenance is required");
        }
        provenance = recommendationProvenance;
    }

    private static int countSeverity(
            List<ScoredCompetency> competencies,
            DiagnosticGapSeverity severity
    ) {
        return (int) competencies.stream().filter(score -> score.severity() == severity).count();
    }

    private static void validate(
            Long assessmentId,
            Long learnerId,
            Long targetJobId,
            String targetJobTitle,
            Instant completedAt,
            int questionCount,
            List<ScoredCompetency> competencies
    ) {
        if (assessmentId == null || assessmentId <= 0 || learnerId == null || learnerId <= 0
                || targetJobId == null || targetJobId <= 0) {
            throw new IllegalArgumentException("Assessment, learner, and target profession identifiers must be positive");
        }
        if (targetJobTitle == null || targetJobTitle.isBlank()) {
            throw new IllegalArgumentException("Target profession title is required");
        }
        if (completedAt == null) {
            throw new IllegalArgumentException("Assessment completion timestamp is required");
        }
        if (questionCount <= 0) {
            throw new IllegalArgumentException("A diagnostic report requires at least one evaluated question");
        }
        if (competencies == null || competencies.isEmpty()) {
            throw new IllegalArgumentException("A diagnostic report requires at least one competency score");
        }
    }
}
