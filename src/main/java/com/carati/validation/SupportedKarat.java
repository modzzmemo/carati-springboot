package com.carati.validation;

import com.carati.model.GoldRate;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** Only the karats the shop has a gold rate for: 9, 14, 18, 21, 22 or 24. */
@Documented
@Constraint(validatedBy = SupportedKarat.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface SupportedKarat {

    String message() default "Karat must be 9, 14, 18, 21, 22 or 24";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<SupportedKarat, Integer> {
        @Override
        public boolean isValid(Integer value, ConstraintValidatorContext context) {
            return value == null || GoldRate.isSupported(value);
        }
    }
}
