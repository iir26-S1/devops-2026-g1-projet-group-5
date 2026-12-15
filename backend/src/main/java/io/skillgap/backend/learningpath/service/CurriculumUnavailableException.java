package io.skillgap.backend.learningpath.service;

public class CurriculumUnavailableException extends RuntimeException {

    public CurriculumUnavailableException(String message) {
        super(message);
    }

    public CurriculumUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
