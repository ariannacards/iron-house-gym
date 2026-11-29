package com.ironhousegym.dto;

import com.ironhousegym.entity.TipoMembresia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ironhousegym.validation.InicioMembresiaValido;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class RegistroClienteWizardDTO {
    @jakarta.validation.constraints.NotNull(message="Ingresa la fecha de nacimiento.")
    @com.ironhousegym.validation.NacimientoValido
    @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private java.time.LocalDate fechaNacimiento;

    @jakarta.validation.constraints.NotBlank(message="Ingresa el celular.")
    @jakarta.validation.constraints.Pattern(regexp="(?:9[0-9]{8})?", message=com.ironhousegym.domain.DatosPersonalesCliente.CELULAR_INVALIDO)
    private String celular;

    public java.time.LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(java.time.LocalDate fecha) { fechaNacimiento = fecha; }
    public String getCelular() { return celular; }
    public void setCelular(String valor) { celular = valor; }



    @NotBlank(message = "Ingresa el nombre completo.")
    @Size(max = 100, message = "El nombre no debe superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa el DNI.")
    @jakarta.validation.constraints.Pattern(regexp = "[0-9]{8}", message = "El DNI debe contener exactamente 8 dígitos numéricos, sin espacios, letras ni símbolos.")
    private String documento;

    @com.ironhousegym.validation.CorreoValido
    private String correo;

    private TipoMembresia tipo; // Compatibilidad con el registro anterior.
    @NotNull(message="Selecciona un tipo de membresía.")
    private Long tipoCatalogoId;
    public Long getTipoCatalogoId(){return tipoCatalogoId;}
    public void setTipoCatalogoId(Long id){this.tipoCatalogoId=id;}

    @NotNull(message = "Selecciona la fecha de inicio.")
    @InicioMembresiaValido
    @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private LocalDate fechaInicio;

    @NotNull(message = "Selecciona un entrenador.")
    private Long entrenadorId;

    private String contrasenaTemporal;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public TipoMembresia getTipo() { return tipo; }
    public void setTipo(TipoMembresia tipo) { this.tipo = tipo; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public Long getEntrenadorId() { return entrenadorId; }
    public void setEntrenadorId(Long entrenadorId) { this.entrenadorId = entrenadorId; }
    public String getContrasenaTemporal() { return contrasenaTemporal; }
    public void setContrasenaTemporal(String contrasenaTemporal) { this.contrasenaTemporal = contrasenaTemporal; }
}
