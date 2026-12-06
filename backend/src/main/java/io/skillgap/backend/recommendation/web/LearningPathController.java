package io.skillgap.backend.recommendation.web;

import io.skillgap.backend.recommendation.service.LearningPathService;
import io.skillgap.backend.recommendation.web.dto.LearningPathRequest;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learners/me")
@RequiredArgsConstructor
public class LearningPathController {

    private final LearningPathService learningPathService;

    @PostMapping("/learning-path")
    public ResponseEntity<LearningPathResponse> recommendLearningPath(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody LearningPathRequest request
    ) {
        return ResponseEntity.ok(learningPathService.recommend(jwt.getSubject(), request));
    }
}
