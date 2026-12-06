package io.skillgap.backend.recommendation.client;

public class MlRequestRejectedException extends RuntimeException {

    public MlRequestRejectedException(String message, Throwable cause) {
        super(message, cause);
    }
}
