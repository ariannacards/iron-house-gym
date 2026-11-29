package com.ironhousegym.dto;
import jakarta.validation.constraints.*;
/** RF16/CU16: datos autorizados; ampliado con nacimiento y celular por el ajuste 18094. */
public class ClienteEdicionDTO {
    @com.ironhousegym.validation.NacimientoValido
    @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private java.time.LocalDate fechaNacimiento;

    @jakarta.validation.constraints.Pattern(regexp="(?:9[0-9]{8})?", message=com.ironhousegym.domain.DatosPersonalesCliente.CELULAR_INVALIDO)
    private String celular;

    public java.time.LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(java.time.LocalDate fecha) { fechaNacimiento = fecha; }
    public String getCelular() { return celular; }
    public void setCelular(String valor) { celular = valor; }


 @NotBlank(message="Ingresa el nombre completo.") @Size(max=100) private String nombre;
 @NotBlank(message="Ingresa el documento de identidad.") @Size(max=30) private String documento;
 @com.ironhousegym.validation.CorreoValido private String correo;
 public String getNombre(){return nombre;} public void setNombre(String v){nombre=v;}
 public String getDocumento(){return documento;} public void setDocumento(String v){documento=v;}
 public String getCorreo(){return correo;} public void setCorreo(String v){correo=v;}
}
