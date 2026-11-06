package io.skillgap.backend.authentication.service;

public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException() {
        super("The email address or password is incorrect.");
    }
}
