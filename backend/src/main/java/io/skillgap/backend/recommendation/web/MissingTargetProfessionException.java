package io.skillgap.backend.recommendation.web;

public class MissingTargetProfessionException extends RuntimeException {

    public MissingTargetProfessionException(String message) {
        super(message);
    }
}
