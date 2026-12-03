package io.skillgap.backend.dashboard.web.dto;

import io.skillgap.backend.dashboard.domain.LearningPathAvailability;
import java.util.List;

public record DashboardLearningPathSummary(
        LearningPathAvailability availability,
        String statusDetail,
        Integer completionPercent,
        int completedModulesCount,
        int totalModulesCount,
        List<DashboardLearningModule> activeModules,
        List<DashboardMilestone> nextMilestones
) {
}
