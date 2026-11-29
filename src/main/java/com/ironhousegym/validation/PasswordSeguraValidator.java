package com.ironhousegym.validation;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
public final class PasswordSeguraValidator implements ConstraintValidator<PasswordSegura,String> {
 public boolean isValid(String valor,ConstraintValidatorContext contexto){
  String error=PoliticaPassword.error(valor);
  if(error==null)return true;
  contexto.disableDefaultConstraintViolation();contexto.buildConstraintViolationWithTemplate(error).addConstraintViolation();return false;
 }
}
