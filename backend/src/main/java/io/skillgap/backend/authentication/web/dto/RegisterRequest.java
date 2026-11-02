package io.skillgap.backend.authentication.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@ValidRegistrationPassword
public record RegisterRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 320, message = "Email must not exceed 320 characters")
        String email,

        String password,

        @NotBlank(message = "Full name is required")
        @Size(max = 120, message = "Full name must not exceed 120 characters")
        String fullName
) {
    public RegisterRequest {
        if (email != null) {
            email = email.strip();
        }
        if (fullName != null) {
            fullName = fullName.strip();
        }
    }

    @Override
    public String toString() {
        return "RegisterRequest[email=[PROTECTED], password=[PROTECTED], fullName=[PROTECTED]]";
    }
}
