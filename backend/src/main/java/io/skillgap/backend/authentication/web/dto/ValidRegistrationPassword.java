package io.skillgap.backend.authentication.web.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = RegistrationPasswordValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidRegistrationPassword {

    String message() default "Password must contain between 8 and 72 characters";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
