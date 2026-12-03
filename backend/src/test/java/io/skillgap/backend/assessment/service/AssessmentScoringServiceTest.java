package io.skillgap.backend.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.DiagnosticGapSeverity;
import io.skillgap.backend.assessment.domain.ScoredCompetency;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import io.skillgap.backend.common.config.AssessmentScoringProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class AssessmentScoringServiceTest {

    @Mock
    private AssessmentDiagnosticReportRepository reportRepository;

    @Mock
    private AssessmentDiagnosticReportWriter reportWriter;

    private AssessmentScoringService scoringService;

    @BeforeEach
    void setUp() {
        scoringService = new AssessmentScoringService(
                reportRepository,
                reportWriter,
                new AssessmentScoringProperties(0.70)
        );
    }

    @Test
    void evaluate_withDifficultyEvidence_shouldPersistSeverityOrderedReport() {
        when(reportWriter.save(any(AssessmentDiagnosticReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AssessmentEvaluationCommand command = command(List.of(
                competency(1L, "Container orchestration", 4,
                        question(2, true, "Routine container operations were demonstrated."),
                        question(4, false, "Pod eviction and rollout diagnosis need reinforcement.")),
                competency(2L, "CI/CD reliability", 3,
                        question(3, true, "Pipeline promotion was handled correctly.")),
                competency(3L, "Infrastructure as code", 4,
                        question(3, true, "Module composition was correct."),
                        question(4, true, "State recovery was handled correctly."))
        ));

        AssessmentDiagnosticReport report = scoringService.evaluate(command);

        assertThat(report.getQuestionCount()).isEqualTo(5);
        assertThat(report.getOverallScorePercent()).isEqualByComparingTo("80.00");
        assertThat(report.getOverallReadinessIndex()).isEqualByComparingTo("0.8182");
        assertThat(report.getCriticalGapsCount()).isEqualTo(1);
        assertThat(report.getModerateGapsCount()).isZero();
        assertThat(report.getMetBenchmarksCount()).isEqualTo(2);
        assertThat(report.getAtTargetCount()).isEqualTo(2);
        assertThat(report.getSkillScores())
                .extracting(result -> result.getSeverity())
                .containsExactly(
                        DiagnosticGapSeverity.CRITICAL_GAP,
                        DiagnosticGapSeverity.BENCHMARK_MET,
                        DiagnosticGapSeverity.BENCHMARK_MET
                );
        assertThat(report.getSkillScores().getFirst().getRationale())
                .contains("Assigned L2 (Advanced Beginner)")
                .contains("Pod eviction and rollout diagnosis");
        verify(reportWriter).save(any(AssessmentDiagnosticReport.class));
    }

    @Test
    void evaluate_whenReportAlreadyExistsForLearner_shouldReturnPersistedReport() {
        AssessmentDiagnosticReport existing = existingReport();
        when(reportRepository.findByAssessmentId(1104L))
                .thenReturn(Optional.of(existing));

        AssessmentDiagnosticReport result = scoringService.evaluate(command(List.of(
                competency(2L, "CI/CD reliability", 3,
                        question(3, true, "Pipeline promotion was handled correctly."))
        )));

        assertThat(result).isSameAs(existing);
    }

    @Test
    void evaluate_whenCandidateLevelEvidenceIsIncorrect_shouldNotAwardThatLevel() {
        when(reportWriter.save(any(AssessmentDiagnosticReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        List<QuestionEvidence> questions = new ArrayList<>();
        for (int index = 0; index < 7; index++) {
            questions.add(question(1, true, "Foundational scenario was correct."));
        }
        for (int index = 0; index < 3; index++) {
            questions.add(question(5, false, "Expert scenario was incorrect."));
        }

        AssessmentDiagnosticReport report = scoringService.evaluate(command(List.of(
                new CompetencyEvidence(1L, "Container orchestration", 5, questions)
        )));

        assertThat(report.getSkillScores().getFirst().getCurrentLevel()).isEqualTo(1);
        assertThat(report.getSkillScores().getFirst().getSeverity())
                .isEqualTo(DiagnosticGapSeverity.CRITICAL_GAP);
    }

    @Test
    void evaluate_whenConcurrentInsertWins_shouldReturnPersistedReport() {
        AssessmentDiagnosticReport persisted = existingReport();
        when(reportRepository.findByAssessmentId(1104L))
                .thenReturn(Optional.empty(), Optional.of(persisted));
        when(reportWriter.save(any(AssessmentDiagnosticReport.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate assessment"));

        AssessmentDiagnosticReport result = scoringService.evaluate(command(List.of(
                competency(2L, "CI/CD reliability", 3,
                        question(3, true, "Pipeline promotion was handled correctly."))
        )));

        assertThat(result).isSameAs(persisted);
    }

    @Test
    void evaluate_whenInsertFailsWithoutPersistedReport_shouldPropagateFailure() {
        DataIntegrityViolationException failure =
                new DataIntegrityViolationException("unrelated constraint violation");
        when(reportWriter.save(any(AssessmentDiagnosticReport.class))).thenThrow(failure);

        assertThatThrownBy(() -> scoringService.evaluate(command(List.of(
                competency(2L, "CI/CD reliability", 3,
                        question(3, true, "Pipeline promotion was handled correctly."))
        ))))
                .isSameAs(failure);
    }

    @Test
    void evaluationCommand_withDuplicateCompetencies_shouldFailFast() {
        CompetencyEvidence duplicate = competency(1L, "Container orchestration", 4,
                question(2, true, "Routine container operations were demonstrated."));

        assertThatThrownBy(() -> command(List.of(duplicate, duplicate)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Assessment evaluation contains duplicate competencies");
    }

    @Test
    void findRecentReportSummaries_whenLimitIsPositive_shouldReturnPagedSummaries() {
        var summary = new AssessmentDiagnosticReportSummary(
                1104L,
                4L,
                "Cloud Platform Engineer",
                Instant.parse("2026-11-25T12:00:00Z"),
                10,
                new BigDecimal("80.00"),
                new BigDecimal("0.7500"),
                1,
                0,
                2
        );
        when(reportRepository.findSummariesByLearnerId(42L, PageRequest.of(0, 5)))
                .thenReturn(List.of(summary));

        List<AssessmentDiagnosticReportSummary> summaries = scoringService.findRecentReportSummaries(42L, 5);

        assertThat(summaries).containsExactly(summary);
    }

    @Test
    void findRecentReportSummaries_whenLimitIsNotPositive_shouldRejectRequest() {
        assertThatThrownBy(() -> scoringService.findRecentReportSummaries(42L, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Report summary limit must be positive");
    }

    @Test
    void findPreviousReadinessIndex_whenPriorAttemptExists_shouldReturnLatestPriorScore() {
        when(reportRepository.findPreviousReadinessIndexes(42L, 4L, 1104L, PageRequest.of(0, 1)))
                .thenReturn(List.of(new BigDecimal("0.6000")));

        Optional<BigDecimal> previous = scoringService.findPreviousReadinessIndex(42L, 4L, 1104L);

        assertThat(previous).contains(new BigDecimal("0.6000"));
    }

    private AssessmentEvaluationCommand command(List<CompetencyEvidence> competencies) {
        return new AssessmentEvaluationCommand(
                1104L,
                42L,
                4L,
                "Cloud Platform Engineer",
                Instant.parse("2026-11-25T12:00:00Z"),
                competencies
        );
    }

    private AssessmentDiagnosticReport existingReport() {
        return AssessmentDiagnosticReport.create(
                1104L,
                42L,
                4L,
                "Cloud Platform Engineer",
                Instant.parse("2026-11-25T12:00:00Z"),
                1,
                BigDecimal.valueOf(100),
                BigDecimal.ONE,
                List.of(new ScoredCompetency(
                        2L,
                        "CI/CD reliability",
                        3,
                        3,
                        0,
                        DiagnosticGapSeverity.BENCHMARK_MET,
                        "Assigned L3 from correct scenario evidence."
                ))
        );
    }

    private CompetencyEvidence competency(
            Long skillId,
            String skillName,
            int targetLevel,
            QuestionEvidence... questions
    ) {
        return new CompetencyEvidence(skillId, skillName, targetLevel, List.of(questions));
    }

    private QuestionEvidence question(int difficulty, boolean correct, String evidence) {
        return new QuestionEvidence(difficulty, correct, evidence);
    }
}
