package io.skillgap.backend.assessment.web;

import io.skillgap.backend.assessment.mapper.AssessmentResultMapper;
import io.skillgap.backend.assessment.service.AssessmentSessionService;
import io.skillgap.backend.assessment.web.dto.ActiveAssessmentSessionResponse;
import io.skillgap.backend.assessment.web.dto.AnswerSavedResponse;
import io.skillgap.backend.assessment.web.dto.AssessmentAnswerSubmissionRequest;
import io.skillgap.backend.assessment.web.dto.AssessmentResultResponse;
import io.skillgap.backend.assessment.web.dto.AssessmentSessionResponse;
import io.skillgap.backend.assessment.web.dto.StartAssessmentRequest;
import io.skillgap.backend.assessment.web.dto.SubmitAssessmentRequest;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
@Validated
public class AssessmentSessionController {

    private final AssessmentSessionService sessions;
    private final AssessmentResultMapper resultMapper;

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentSessionResponse start(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StartAssessmentRequest request
    ) {
        return sessions.start(learnerId(jwt), request);
    }

    @GetMapping("/sessions/active")
    public ResponseEntity<ActiveAssessmentSessionResponse> getActiveSession(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Optional<ActiveAssessmentSessionResponse> active = sessions.getActiveSession(learnerId(jwt));
        return active.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/sessions/{id}")
    public AssessmentSessionResponse getSession(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return sessions.getSession(id, learnerId(jwt));
    }

    @PutMapping("/sessions/{id}/answers")
    public AnswerSavedResponse saveAnswer(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AssessmentAnswerSubmissionRequest request
    ) {
        return sessions.saveAnswer(id, learnerId(jwt), request);
    }

    @PostMapping("/{id}/submit")
    public AssessmentResultResponse submit(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SubmitAssessmentRequest request
    ) {
        return resultMapper.toResponse(sessions.submit(id, learnerId(jwt), request));
    }

    private Long learnerId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw new AuthenticationFailedException();
        }
    }
}
