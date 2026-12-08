package io.skillgap.backend.recommendation.client;

/**
 * Raised when the ML service rejects a request payload.
 *
 * <p>The ML response body is intentionally not carried: it can echo learner-derived features and must
 * never reach an exception message, a problem detail, or a log line.
 */
public class MlRequestRejectedException extends RuntimeException {

    private final int statusCode;

    public MlRequestRejectedException(String path, int statusCode) {
        super("ML service rejected the payload for " + path + " with HTTP " + statusCode);
        this.statusCode = statusCode;
    }

    public int statusCode() {
        return statusCode;
    }
}
