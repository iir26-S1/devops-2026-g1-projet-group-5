package io.skillgap.backend.assessment.web.dto;

import java.util.List;

public record AssessmentQuestionItem(
        Long id,
        Long skillId,
        String skillName,
        int difficulty,
        String prompt,
        List<AssessmentQuestionOption> options,
        List<Integer> selectedOptionIds
) {
}
