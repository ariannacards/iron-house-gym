package com.ironhousegym.dto;

import com.ironhousegym.entity.TipoMembresia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class RegistroClienteWizardDTO {

    @NotBlank(message = "Ingresa el nombre completo.")
    @Size(max = 100, message = "El nombre no debe superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa el documento.")
    @Size(max = 30, message = "El documento no debe superar los 30 caracteres.")
    private String documento;

    @com.ironhousegym.validation.CorreoValido
    private String correo;

    private TipoMembresia tipo; // Compatibilidad con el registro anterior.
    @NotNull(message="Selecciona un tipo de membresía.")
    private Long tipoCatalogoId;
    public Long getTipoCatalogoId(){return tipoCatalogoId;}
    public void setTipoCatalogoId(Long id){this.tipoCatalogoId=id;}

    @NotNull(message = "Selecciona la fecha de inicio.")
    @PastOrPresent(message = "La fecha de inicio no puede ser futura.")
    private LocalDate fechaInicio;

    @NotNull(message = "Selecciona un entrenador.")
    private Long entrenadorId;

    @NotBlank(message = "Genera una contraseña temporal.")
    @Size(min = 12, max = 64, message = "La contraseña temporal debe tener al menos 12 caracteres.")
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
