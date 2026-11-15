package io.skillgap.backend.recommendation.service;

public class RecommendationTargetNotFoundException extends RuntimeException {

    public RecommendationTargetNotFoundException(String message) {
        super(message);
    }
}
