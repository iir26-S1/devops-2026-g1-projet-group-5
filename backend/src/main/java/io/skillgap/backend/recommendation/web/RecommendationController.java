package io.skillgap.backend.recommendation.web;

import io.skillgap.backend.account.service.UserProfileService;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.recommendation.service.LearningRecommendationService;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendationRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
@Slf4j
public class RecommendationController {

    private final LearningRecommendationService recommendationService;
    private final UserProfileService userProfileService;

    @PostMapping
    public LearningPathResponse recommend(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RecommendationRequest request
    ) {
        UserResponse learner = userProfileService.getCurrentUser(jwt.getSubject());
        if (learner.targetJobId() == null) {
            throw new MissingTargetProfessionException(
                    "Select a target profession before requesting recommendations");
        }
        return recommendationService.recommend(learner.id(), learner.targetJobId(), request);
    }
}