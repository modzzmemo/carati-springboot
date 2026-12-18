package com.carati.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * A custom validation rule, used like the built-in ones:  @ValidPhone private String phone;
 * It accepts any phone number that PhoneNumbers can turn into international form.
 */
@Documented
@Constraint(validatedBy = ValidPhone.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPhone {

    String message() default "Enter a valid mobile number, for example 01001234567 or +201001234567";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidPhone, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            // Empty is left to @NotBlank, so the user sees one message, not two.
            if (value == null || value.isBlank()) return true;
            return PhoneNumbers.normalize(value).isPresent();
        }
    }
}
