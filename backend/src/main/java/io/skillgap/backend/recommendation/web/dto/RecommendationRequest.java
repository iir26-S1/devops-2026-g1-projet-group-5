package io.skillgap.backend.recommendation.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RecommendationRequest(
        @NotEmpty @Valid List<@NotNull @Valid SkillAssessmentInput> skillAssessments,
        @Min(1) @Max(20) Integer maxRecommendations
) {
}