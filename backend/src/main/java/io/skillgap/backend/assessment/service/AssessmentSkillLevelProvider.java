package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.CompetencyDiagnosticResult;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssessmentSkillLevelProvider implements SkillLevelProvider {

    private final AssessmentDiagnosticReportRepository reportRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AssessedSkillLevel> assessedLevels(long learnerId) {
        return latestReport(learnerId).map(report -> report.getSkillScores().stream()
                .map(score -> new AssessedSkillLevel(
                        score.getSkillId(),
                        score.getCurrentLevel(),
                        score.getTargetLevel()))
                .toList()).orElseGet(List::of);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> acquiredSkillIds(long learnerId) {
        return latestReport(learnerId).map(report -> report.getSkillScores().stream()
                .filter(score -> score.getCurrentLevel() >= score.getTargetLevel())
                .map(CompetencyDiagnosticResult::getSkillId)
                .sorted()
                .toList()).orElseGet(List::of);
    }

    private java.util.Optional<AssessmentDiagnosticReport> latestReport(long learnerId) {
        return reportRepository.findFirstByLearnerIdOrderByCompletedAtDesc(learnerId);
    }
}
