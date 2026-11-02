package io.skillgap.backend.authentication.web.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RegistrationPasswordValidator implements ConstraintValidator<ValidRegistrationPassword, RegisterRequest> {

    @Override
    public boolean isValid(RegisterRequest request, ConstraintValidatorContext context) {
        if (request == null || request.password() == null) {
            return false;
        }
        int length = request.password().length();
        return length >= 8 && length <= 72;
    }
}
