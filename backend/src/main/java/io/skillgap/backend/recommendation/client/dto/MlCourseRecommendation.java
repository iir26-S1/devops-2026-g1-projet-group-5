package io.skillgap.backend.recommendation.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MlCourseRecommendation(
        String courseId,
        String title,
        String provider,
        Integer targetSkillId,
        Integer estimatedHours,
        String difficulty,
        Double confidenceScore,
        List<String> targetSkills
) {
}
