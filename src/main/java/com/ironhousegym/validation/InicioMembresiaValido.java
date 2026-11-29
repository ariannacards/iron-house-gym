package com.ironhousegym.validation;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;
@Target({ElementType.FIELD,ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy=InicioMembresiaValidator.class)
public @interface InicioMembresiaValido {
 String message() default com.ironhousegym.domain.FechaInicioMembresia.MENSAJE;
 Class<?>[] groups() default {};
 Class<? extends Payload>[] payload() default {};
}
