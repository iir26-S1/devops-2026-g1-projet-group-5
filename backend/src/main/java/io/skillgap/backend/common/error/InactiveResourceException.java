package io.skillgap.backend.common.error;

public class InactiveResourceException extends RuntimeException {

    public InactiveResourceException(String message) {
        super(message);
    }
}

