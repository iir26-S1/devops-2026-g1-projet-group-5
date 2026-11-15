package io.skillgap.backend.recommendation.service;

public class RecommendationNotAvailableException extends RuntimeException {

    public RecommendationNotAvailableException(String message) {
        super(message);
    }
}
