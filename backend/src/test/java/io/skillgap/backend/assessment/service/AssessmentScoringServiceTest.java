package io.skillgap.backend.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.DiagnosticGapSeverity;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import io.skillgap.backend.common.config.AssessmentScoringProperties;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssessmentScoringServiceTest {

    @Mock
    private AssessmentDiagnosticReportRepository reportRepository;

    private AssessmentScoringService scoringService;

    @BeforeEach
    void setUp() {
        scoringService = new AssessmentScoringService(
                reportRepository,
                new AssessmentScoringProperties(0.70)
        );
    }

    @Test
    void evaluate_withDifficultyEvidence_shouldPersistSeverityOrderedReport() {
        when(reportRepository.save(any(AssessmentDiagnosticReport.class)))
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
        verify(reportRepository).save(any(AssessmentDiagnosticReport.class));
    }

    @Test
    void evaluate_whenReportAlreadyExistsForLearner_shouldReturnPersistedReport() {
        AssessmentDiagnosticReport existing = AssessmentDiagnosticReport.create(
                1104L,
                42L,
                4L,
                "Cloud Platform Engineer",
                Instant.parse("2026-11-25T12:00:00Z"),
                1,
                java.math.BigDecimal.valueOf(100),
                java.math.BigDecimal.ONE,
                List.of(new io.skillgap.backend.assessment.domain.ScoredCompetency(
                        2L,
                        "CI/CD reliability",
                        3,
                        3,
                        0,
                        DiagnosticGapSeverity.BENCHMARK_MET,
                        "Assigned L3 from correct scenario evidence."
                ))
        );
        when(reportRepository.findByAssessmentIdAndLearnerId(1104L, 42L))
                .thenReturn(Optional.of(existing));

        AssessmentDiagnosticReport result = scoringService.evaluate(command(List.of(
                competency(2L, "CI/CD reliability", 3,
                        question(3, true, "Pipeline promotion was handled correctly."))
        )));

        assertThat(result).isSameAs(existing);
    }

    @Test
    void evaluationCommand_withDuplicateCompetencies_shouldFailFast() {
        CompetencyEvidence duplicate = competency(1L, "Container orchestration", 4,
                question(2, true, "Routine container operations were demonstrated."));

        assertThatThrownBy(() -> command(List.of(duplicate, duplicate)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Assessment evaluation contains duplicate competencies");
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
