package com.ironhousegym.validation;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import com.ironhousegym.domain.FechaInicioMembresia;
public class InicioMembresiaValidator implements ConstraintValidator<InicioMembresiaValido,LocalDate> {
 public boolean isValid(LocalDate value,ConstraintValidatorContext context){
  if(value==null)return true; // @NotNull aporta el mensaje de campo obligatorio.
  try{FechaInicioMembresia.validar(value);return true;}
  catch(IllegalArgumentException ex){return false;}
 }
}
