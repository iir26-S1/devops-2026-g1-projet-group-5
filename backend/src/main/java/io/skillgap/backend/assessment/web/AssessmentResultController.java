package io.skillgap.backend.assessment.web;

import io.skillgap.backend.assessment.mapper.AssessmentResultMapper;
import io.skillgap.backend.assessment.service.AssessmentScoringService;
import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import java.util.List;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
@Validated
public class AssessmentResultController {

    private final AssessmentScoringService scoringService;
    private final AssessmentResultMapper resultMapper;

    @GetMapping("/history")
    public List<AssessmentResultResponse> getHistory(@AuthenticationPrincipal Jwt jwt) {
        return scoringService.getReportHistory(learnerId(jwt)).stream()
                .map(resultMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}/results")
    public AssessmentResultResponse getResults(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return resultMapper.toResponse(scoringService.getReport(id, learnerId(jwt)));
    }

    private Long learnerId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw new AuthenticationFailedException();
        }
    }
}
