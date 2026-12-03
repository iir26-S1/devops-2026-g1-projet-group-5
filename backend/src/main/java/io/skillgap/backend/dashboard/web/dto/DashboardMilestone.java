package io.skillgap.backend.dashboard.web.dto;

public record DashboardMilestone(
        Long competencyId,
        String competencyName,
        int targetLevel,
        Integer observedLevel,
        int completedResourcesCount,
        int totalResourcesCount
) {
}
