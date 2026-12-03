package io.skillgap.backend.dashboard.web;

import io.skillgap.backend.dashboard.service.LearnerDashboardService;
import io.skillgap.backend.dashboard.web.dto.LearnerDashboardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learners/me")
@RequiredArgsConstructor
public class LearnerDashboardController {

    private final LearnerDashboardService dashboardService;

    @GetMapping("/dashboard")
    public LearnerDashboardResponse getDashboard(@AuthenticationPrincipal Jwt jwt) {
        return dashboardService.getDashboard(jwt.getSubject());
    }
}
