package io.skillgap.backend.recommendation.client.dto;

public record MlPriorityGapItem(
        Integer skillId,
        String skillName,
        String severity,
        Double gapScore
) {
}
