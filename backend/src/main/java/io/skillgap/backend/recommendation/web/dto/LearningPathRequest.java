package io.skillgap.backend.recommendation.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request for a learning path.
 *
 * <p>It deliberately carries no skill levels: assessed levels and acquired skills are read from
 * {@code SkillLevelProvider}, never from the client. Only the number of results is client-controlled.
 */
public record LearningPathRequest(
        @NotNull @Min(1) @Max(20) Integer maxRecommendations
) {
}
