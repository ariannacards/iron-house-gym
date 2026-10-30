package com.ironhousegym.validation;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;
@Documented @Constraint(validatedBy=CorreoValidator.class)
@Target({ElementType.FIELD,ElementType.PARAMETER}) @Retention(RetentionPolicy.RUNTIME)
public @interface CorreoValido {
 String message() default "Revisa el correo electrónico.";
 Class<?>[] groups() default {};
 Class<? extends Payload>[] payload() default {};
}
