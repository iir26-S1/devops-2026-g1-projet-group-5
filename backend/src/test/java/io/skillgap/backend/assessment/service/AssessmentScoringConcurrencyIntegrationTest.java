package io.skillgap.backend.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AssessmentScoringConcurrencyIntegrationTest {

    @Autowired
    private AssessmentScoringService scoringService;

    @Autowired
    private AssessmentDiagnosticReportRepository reportRepository;

    @BeforeEach
    void setUp() {
        reportRepository.deleteAll();
    }

    @Test
    void evaluate_whenSubmittedConcurrently_shouldReturnSinglePersistedReport() throws Exception {
        AssessmentEvaluationCommand command = new AssessmentEvaluationCommand(
                9104L,
                42L,
                4L,
                "Cloud Platform Engineer",
                Instant.parse("2026-11-25T12:00:00Z"),
                List.of(new CompetencyEvidence(
                        2L,
                        "CI/CD reliability",
                        3,
                        List.of(new QuestionEvidence(
                                3,
                                true,
                                "Pipeline promotion was handled correctly."
                        ))
                ))
        );
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);

        try {
            var first = executor.submit(() -> evaluateAfterSignal(command, start));
            var second = executor.submit(() -> evaluateAfterSignal(command, start));
            start.countDown();

            AssessmentDiagnosticReport firstResult = first.get(10, TimeUnit.SECONDS);
            AssessmentDiagnosticReport secondResult = second.get(10, TimeUnit.SECONDS);

            assertThat(firstResult.getId()).isNotNull();
            assertThat(secondResult.getId()).isEqualTo(firstResult.getId());
            assertThat(reportRepository.count()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private AssessmentDiagnosticReport evaluateAfterSignal(
            AssessmentEvaluationCommand command,
            CountDownLatch start
    ) throws InterruptedException {
        start.await();
        return scoringService.evaluate(command);
    }
}
