package io.skillgap.backend.learningpath.web.dto;

import java.time.Instant;
import java.util.List;

public record LearningCurriculumResponse(
        Long curriculumId,
        Long targetJobId,
        String targetJobTitle,
        Instant generatedAt,
        String recommendationSource,
        String modelStatus,
        String modelVersion,
        int completedMilestones,
        int totalMilestones,
        int progressPercentage,
        List<CurriculumMilestoneResponse> milestones
) {
}
