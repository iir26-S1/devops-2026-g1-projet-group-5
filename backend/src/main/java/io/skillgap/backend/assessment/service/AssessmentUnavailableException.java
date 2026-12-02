package io.skillgap.backend.assessment.service;

public class AssessmentUnavailableException extends RuntimeException {

    public AssessmentUnavailableException(String message) {
        super(message);
    }
}
