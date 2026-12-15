package io.skillgap.backend.learningpath.web;

import io.skillgap.backend.learningpath.service.LearningCurriculumService;
import io.skillgap.backend.learningpath.web.dto.LearningCurriculumResponse;
import io.skillgap.backend.learningpath.web.dto.MilestoneCompletionRequest;
import io.skillgap.backend.recommendation.web.dto.LearningPathRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learners/me/learning-path/curriculum")
@RequiredArgsConstructor
public class LearningCurriculumController {

    private final LearningCurriculumService learningCurriculumService;

    @PostMapping
    public ResponseEntity<LearningCurriculumResponse> generate(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody LearningPathRequest request
    ) {
        return ResponseEntity.ok(learningCurriculumService.generate(jwt.getSubject(), request));
    }

    @GetMapping("/active")
    public ResponseEntity<LearningCurriculumResponse> active(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(learningCurriculumService.active(jwt.getSubject()));
    }

    @PutMapping("/milestones/{milestoneId}")
    public ResponseEntity<LearningCurriculumResponse> updateMilestoneCompletion(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long milestoneId,
            @Valid @RequestBody MilestoneCompletionRequest request
    ) {
        return ResponseEntity.ok(
                learningCurriculumService.updateMilestoneCompletion(jwt.getSubject(), milestoneId, request));
    }
}
