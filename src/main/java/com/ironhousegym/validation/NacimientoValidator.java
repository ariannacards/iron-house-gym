package com.ironhousegym.validation;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
public class NacimientoValidator implements ConstraintValidator<NacimientoValido, LocalDate> {
 public boolean isValid(LocalDate fecha, ConstraintValidatorContext contexto) {
  return fecha == null || (fecha.getYear() >= 1 && !fecha.isAfter(com.ironhousegym.domain.FechaInicioMembresia.hoy()));
 }
}
