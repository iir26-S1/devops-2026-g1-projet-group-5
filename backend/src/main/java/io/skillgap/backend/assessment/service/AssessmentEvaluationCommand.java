package io.skillgap.backend.assessment.service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record AssessmentEvaluationCommand(
        Long assessmentId,
        Long learnerId,
        Long targetJobId,
        String targetJobTitle,
        Instant completedAt,
        List<CompetencyEvidence> competencies
) {
    public AssessmentEvaluationCommand {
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
        if (competencies == null || competencies.isEmpty()) {
            throw new IllegalArgumentException("Assessment evaluation requires competency evidence");
        }
        Set<Long> skillIds = new HashSet<>();
        if (competencies.stream().anyMatch(competency -> !skillIds.add(competency.skillId()))) {
            throw new IllegalArgumentException("Assessment evaluation contains duplicate competencies");
        }
        competencies = List.copyOf(competencies);
    }
}
