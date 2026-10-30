package com.ironhousegym.validation;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
public class CorreoValidator implements ConstraintValidator<CorreoValido,String>{
 @Override public boolean isValid(String valor,ConstraintValidatorContext contexto){
  String error=ValidadorCorreo.error(valor);
  if(error==null)return true;
  contexto.disableDefaultConstraintViolation();contexto.buildConstraintViolationWithTemplate(error).addConstraintViolation();return false;
 }
}
