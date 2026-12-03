package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.DiagnosticGapSeverity;
import io.skillgap.backend.assessment.domain.MasteryLevel;
import io.skillgap.backend.assessment.domain.RecommendationProvenance;
import io.skillgap.backend.assessment.domain.ScoredCompetency;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import io.skillgap.backend.common.config.AssessmentScoringProperties;
import io.skillgap.backend.common.error.DuplicateResourceException;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class AssessmentScoringService {

    private static final int MAX_RATIONALE_LENGTH = 2000;

    private final AssessmentDiagnosticReportRepository reportRepository;
    private final AssessmentDiagnosticReportWriter reportWriter;
    private final AssessmentScoringProperties scoringProperties;

    public AssessmentDiagnosticReport evaluate(AssessmentEvaluationCommand command) {
        var existingReport = reportRepository.findByAssessmentId(command.assessmentId());
        if (existingReport.isPresent()) {
            return requireSameLearner(existingReport.get(), command.learnerId());
        }

        List<ScoredCompetency> scoredCompetencies = command.competencies().stream()
                .map(this::scoreCompetency)
                .sorted(scoredCompetencyOrder())
                .toList();
        int questionCount = command.competencies().stream()
                .mapToInt(competency -> competency.questions().size())
                .sum();

        AssessmentDiagnosticReport report = AssessmentDiagnosticReport.create(
                command.assessmentId(),
                command.learnerId(),
                command.targetJobId(),
                command.targetJobTitle(),
                command.completedAt(),
                questionCount,
                calculateOverallScore(command),
                calculateReadiness(scoredCompetencies),
                scoredCompetencies
        );
        try {
            return reportWriter.save(report);
        } catch (DataIntegrityViolationException exception) {
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                throw exception;
            }
            return reportRepository.findByAssessmentId(command.assessmentId())
                    .map(existing -> requireSameLearner(existing, command.learnerId()))
                    .orElseThrow(() -> exception);
        }
    }

    @Transactional(readOnly = true)
    public AssessmentDiagnosticReport getReport(Long assessmentId, Long learnerId) {
        return reportRepository.findByAssessmentIdAndLearnerId(assessmentId, learnerId)
                .orElseThrow(() -> new EntityNotFoundException("Assessment diagnostic report not found"));
    }

    @Transactional(readOnly = true)
    public long countCompletedReports(Long learnerId) {
        return reportRepository.countByLearnerId(learnerId);
    }

    @Transactional(readOnly = true)
    public List<AssessmentDiagnosticReportSummary> findRecentReportSummaries(Long learnerId, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Report summary limit must be positive");
        }
        return reportRepository.findSummariesByLearnerId(learnerId, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public Optional<BigDecimal> findPreviousReadinessIndex(
            Long learnerId,
            Long targetJobId,
            Long excludedAssessmentId
    ) {
        return reportRepository.findPreviousReadinessIndexes(
                learnerId,
                targetJobId,
                excludedAssessmentId,
                PageRequest.of(0, 1)
        ).stream().findFirst();
    }

    @Transactional
    public AssessmentDiagnosticReport attachProvenance(
            Long assessmentId,
            Long learnerId,
            RecommendationProvenance provenance
    ) {
        AssessmentDiagnosticReport report = reportRepository.findByAssessmentIdAndLearnerId(
                        assessmentId,
                        learnerId
                )
                .orElseThrow(() -> new EntityNotFoundException("Assessment diagnostic report not found"));
        report.attachProvenance(provenance);
        return report;
    }

    private ScoredCompetency scoreCompetency(CompetencyEvidence evidence) {
        int currentLevel = determineCurrentLevel(evidence.questions());
        int gap = currentLevel - evidence.targetLevel();
        DiagnosticGapSeverity severity = DiagnosticGapSeverity.fromDelta(gap);
        return new ScoredCompetency(
                evidence.skillId(),
                evidence.skillName(),
                currentLevel,
                evidence.targetLevel(),
                gap,
                severity,
                buildRationale(currentLevel, evidence.questions())
        );
    }

    private int determineCurrentLevel(List<QuestionEvidence> questions) {
        for (int level = MasteryLevel.L5.value(); level >= MasteryLevel.L1.value(); level--) {
            int candidateLevel = level;
            List<QuestionEvidence> levelEvidence = questions.stream()
                    .filter(question -> question.difficulty() == candidateLevel)
                    .toList();
            if (levelEvidence.isEmpty()) {
                continue;
            }
            List<QuestionEvidence> cumulativeEvidence = questions.stream()
                    .filter(question -> question.difficulty() <= candidateLevel)
                    .toList();
            if (meetsMasteryThreshold(levelEvidence) && meetsMasteryThreshold(cumulativeEvidence)) {
                return candidateLevel;
            }
        }
        return MasteryLevel.L1.value();
    }

    private boolean meetsMasteryThreshold(List<QuestionEvidence> evidence) {
        long correctCount = evidence.stream().filter(QuestionEvidence::correct).count();
        return (double) correctCount / evidence.size() >= scoringProperties.masteryThreshold();
    }

    private AssessmentDiagnosticReport requireSameLearner(
            AssessmentDiagnosticReport report,
            Long learnerId
    ) {
        if (!report.getLearnerId().equals(learnerId)) {
            throw new DuplicateResourceException("Assessment diagnostic report already exists");
        }
        return report;
    }

    private String buildRationale(int currentLevel, List<QuestionEvidence> questions) {
        long correctCount = questions.stream().filter(QuestionEvidence::correct).count();
        MasteryLevel level = MasteryLevel.fromValue(currentLevel);
        String summary = "Assigned %s (%s) from %d of %d correct scenario responses."
                .formatted(level.name(), level.label(), correctCount, questions.size());
        String evidence = questions.stream()
                .filter(question -> !question.correct())
                .sorted(Comparator.comparingInt(QuestionEvidence::difficulty).reversed())
                .map(QuestionEvidence::diagnosticEvidence)
                .findFirst()
                .map(detail -> " Priority evidence: " + detail.trim())
                .orElse(" All evaluated scenario responses were correct.");
        String rationale = summary + evidence;
        return rationale.length() <= MAX_RATIONALE_LENGTH
                ? rationale
                : rationale.substring(0, MAX_RATIONALE_LENGTH - 1).trim() + "…";
    }

    private BigDecimal calculateOverallScore(AssessmentEvaluationCommand command) {
        long questionCount = command.competencies().stream()
                .flatMap(competency -> competency.questions().stream())
                .count();
        long correctCount = command.competencies().stream()
                .flatMap(competency -> competency.questions().stream())
                .filter(QuestionEvidence::correct)
                .count();
        return BigDecimal.valueOf(correctCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(questionCount), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateReadiness(List<ScoredCompetency> competencies) {
        int demonstratedLevels = competencies.stream()
                .mapToInt(score -> Math.min(score.currentLevel(), score.targetLevel()))
                .sum();
        int requiredLevels = competencies.stream().mapToInt(ScoredCompetency::targetLevel).sum();
        return BigDecimal.valueOf(demonstratedLevels)
                .divide(BigDecimal.valueOf(requiredLevels), 4, RoundingMode.HALF_UP);
    }

    private Comparator<ScoredCompetency> scoredCompetencyOrder() {
        return Comparator.comparingInt((ScoredCompetency score) -> severityOrder(score.severity()))
                .thenComparingInt(ScoredCompetency::gap)
                .thenComparing(ScoredCompetency::skillName, String.CASE_INSENSITIVE_ORDER);
    }

    private int severityOrder(DiagnosticGapSeverity severity) {
        return switch (severity) {
            case CRITICAL_GAP -> 0;
            case MODERATE_GAP -> 1;
            case BENCHMARK_MET -> 2;
        };
    }
}
