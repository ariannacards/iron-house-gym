package com.ironhousegym.validation;
import java.util.Locale;
/** Reglas comunes para el alta y la edición administrativa autorizada. */
public final class DatosCliente {
 private DatosCliente(){}
 public static String dni(String valor){
  if(valor==null||valor.isBlank())throw new IllegalArgumentException("Ingresa el DNI.");
  if(!valor.matches("[0-9]{8}"))throw new IllegalArgumentException("El DNI debe contener exactamente 8 dígitos numéricos, sin espacios, letras ni símbolos.");
  return valor;
 }
 public static String nombre(String valor){
  String v=valor==null?"":valor.trim();
  if(v.isBlank())throw new IllegalArgumentException("Ingresa el nombre completo.");
  if(!v.codePoints().anyMatch(Character::isLetter) || v.length()>100 || !v.matches("[\\p{L}\\p{M} .'-]+"))throw new IllegalArgumentException("El nombre admite letras, espacios, punto, apóstrofo y guion, hasta 100 caracteres.");
  return v;
 }
 public static String documento(String valor){
  String v=valor==null?"":valor.trim().toUpperCase(Locale.ROOT);
  if(v.isBlank())throw new IllegalArgumentException("Ingresa el documento de identidad.");
  if(!v.codePoints().anyMatch(Character::isLetterOrDigit) || v.length()>30 || !v.matches("[\\p{L}\\p{N}-]+"))throw new IllegalArgumentException("El documento admite letras, números y guiones, hasta 30 caracteres.");
  return v;
 }
 public static String correo(String valor){ValidadorCorreo.validar(valor);return valor.trim().toLowerCase(Locale.ROOT);}
}
