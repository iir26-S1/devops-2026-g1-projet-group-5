package io.skillgap.backend.account.service;

public class RoleChangeConflictException extends RuntimeException {

    public RoleChangeConflictException(String message) {
        super(message);
    }
}
