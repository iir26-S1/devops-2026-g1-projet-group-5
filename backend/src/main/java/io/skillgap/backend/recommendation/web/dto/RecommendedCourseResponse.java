package io.skillgap.backend.recommendation.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;

public record RecommendedCourseResponse(
        String courseId,
        String title,
        String provider,
        Long targetSkillId,
        Integer estimatedHours,
        String difficulty,
        Double confidenceScore,
        @JsonIgnore List<String> targetSkills
) {
}
