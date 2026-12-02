package io.skillgap.backend.assessment.web.dto;

import java.time.Instant;
import java.util.List;

public record AnswerSavedResponse(
        Long questionId,
        List<Integer> selectedOptionIds,
        Instant savedAt
) {
}
