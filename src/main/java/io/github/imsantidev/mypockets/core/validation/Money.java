package io.github.imsantidev.mypockets.core.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

/**
 * Amount that fits in a {@code NUMERIC(19,2)} column. {@code null} is valid. The limits seem to repeat
 * {@code @Digits}, but it accepts numbers with a huge exponent, such as {@code 1e2147483647}.
 */
@Digits(integer = 17, fraction = 2)
@DecimalMin(Money.MIN)
@DecimalMax(Money.MAX)
@Documented
@Constraint(validatedBy = {})
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface Money {

    String MIN = "-99999999999999999.99";
    String MAX = "99999999999999999.99";

    String message() default "";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
