package com.ironhousegym.validation;
/** Reglas de formato compartidas por DTO, servicios y acceso. */
public final class ValidadorCorreo {
 private ValidadorCorreo(){}
 public static String error(String valor){
  if(valor==null || valor.isBlank())return "Ingresa tu correo electrónico.";
  String correo=valor.trim();
  if(correo.length()>150)return "El correo no debe superar los 150 caracteres.";
  if(correo.chars().anyMatch(Character::isWhitespace))return "El correo no puede contener espacios. Ejemplo: ana@correo.com.";
  int arroba=correo.indexOf('@');
  if(arroba<0)return "Falta el símbolo @. Escribe tu correo así: ana@correo.com.";
  if(arroba!=correo.lastIndexOf('@'))return "El correo debe contener una sola @. Ejemplo: ana@correo.com.";
  if(arroba==0)return "Falta el nombre antes de @. Ejemplo: ana@correo.com.";
  String local=correo.substring(0,arroba),dominio=correo.substring(arroba+1);
  if(dominio.isBlank())return "Falta el dominio después de @. Ejemplo: ana@correo.com.";
  if(!dominio.contains("."))return "Al dominio le falta un punto y su extensión, como .com, .pe u .org.";
  if(dominio.endsWith("."))return "Falta la extensión después del punto, como .com, .pe u .org.";
  String extension=dominio.substring(dominio.lastIndexOf('.')+1);
  if(!extension.matches("[A-Za-z]{2,63}"))return "Revisa la extensión del dominio. Usa una válida, como .com, .pe u .org.";
  for(String parte:dominio.split("\\.",-1))
   if(!parte.matches("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"))
    return "El dominio tiene un punto o guion mal ubicado. Ejemplo: ana@correo.com.";
  if(local.length()>64 || local.startsWith(".") || local.endsWith(".") || local.contains("..") || !local.matches("[A-Za-z0-9.!#$%&'*+/=?^_`{}|~-]+"))
   return "Revisa el nombre antes de @: contiene caracteres o puntos mal ubicados.";
  return null;
 }
 public static void validar(String valor){
  String error=error(valor);if(error!=null)throw new IllegalArgumentException(error);
 }
}
