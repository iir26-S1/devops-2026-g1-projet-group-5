package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.MasteryLevel;
import java.util.List;

public record CompetencyEvidence(
        Long skillId,
        String skillName,
        int targetLevel,
        List<QuestionEvidence> questions
) {
    public CompetencyEvidence {
        if (skillId == null || skillId <= 0) {
            throw new IllegalArgumentException("Skill identifier must be positive");
        }
        if (skillName == null || skillName.isBlank()) {
            throw new IllegalArgumentException("Skill name is required");
        }
        MasteryLevel.fromValue(targetLevel);
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("Competency evidence requires at least one question");
        }
        questions = List.copyOf(questions);
    }
}
