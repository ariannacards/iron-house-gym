package com.ironhousegym.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
@ControllerAdvice
public class ErroresControllerAdvice {
 private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(ErroresControllerAdvice.class);
 @ExceptionHandler(AccessDeniedException.class) @ResponseStatus(HttpStatus.FORBIDDEN)
 public String acceso(Model model){return mensaje(model,403,"No tienes permiso para consultar o modificar este registro. Regresa a tu área de trabajo.");}
 @ExceptionHandler(DataIntegrityViolationException.class) @ResponseStatus(HttpStatus.CONFLICT)
 public String duplicado(DataIntegrityViolationException ex,Model model){
  LOG.warn("Conflicto al guardar un registro",ex);
  return mensaje(model,409,"No se pudo guardar el registro porque sus datos coinciden con otro registro o cambiaron mientras lo editabas. Revisa el correo, documento y código e inténtalo otra vez.");
 }
 @ExceptionHandler(DataAccessException.class) @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
 public String base(DataAccessException ex,Model model){
  LOG.error("No se pudo completar la operación en la base de datos",ex);
  return mensaje(model,503,"No pudimos completar la operación con la base de datos. Espera unos segundos y vuelve a intentarlo. Si continúa, contacta al administrador.");
 }
 @ExceptionHandler(MethodArgumentTypeMismatchException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public String formato(Model model){return mensaje(model,400,"El enlace o dato enviado no tiene el formato esperado. Regresa al listado y selecciona nuevamente el registro.");}
 @ExceptionHandler(ResponseStatusException.class)
 public org.springframework.web.servlet.ModelAndView registro(ResponseStatusException ex){
  var vista=new org.springframework.web.servlet.ModelAndView("error-operacion");vista.setStatus(ex.getStatusCode());
  vista.addObject("codigo",ex.getStatusCode().value());vista.addObject("mensaje","No encontramos el registro solicitado o ya no está disponible. Regresa al listado para continuar.");return vista;
 }
 @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public String validacion(Model model){return mensaje(model,400,"No se pudo completar la operación. Revisa los datos del formulario y vuelve a intentarlo.");}
 private String mensaje(Model model,int codigo,String texto){model.addAttribute("codigo",codigo);model.addAttribute("mensaje",texto);return "error-operacion";}
}
