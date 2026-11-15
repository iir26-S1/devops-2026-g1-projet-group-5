package io.skillgap.backend.assessment.web.dto;

import java.util.List;

public record AdminQuestionResponse(
    Long id,
    Long skillId,
    String prompt,
    int difficulty,
    List<String> options,
    List<Integer> correctOptionIndexes,
    String explanation
) {
}
