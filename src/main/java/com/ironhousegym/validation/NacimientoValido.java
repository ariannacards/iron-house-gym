package com.ironhousegym.validation;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy=NacimientoValidator.class)
public @interface NacimientoValido {
 String message() default com.ironhousegym.domain.DatosPersonalesCliente.FECHA_INVALIDA;
 Class<?>[] groups() default {};
 Class<? extends Payload>[] payload() default {};
}
