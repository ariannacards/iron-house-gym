
package com.ironhousegym.dto;

import com.ironhousegym.entity.TipoMembresia;
import jakarta.validation.constraints.NotNull;
import com.ironhousegym.validation.InicioMembresiaValido;

import java.time.LocalDate;

public class RegistroMembresiaDTO {

    @NotNull(message = "Selecciona un cliente.")
    private Long clienteId;

    @NotNull(message = "Selecciona un entrenador.")
    private Long entrenadorId;

    private TipoMembresia tipo; // Compatibilidad con el registro anterior.
    @NotNull(message="Selecciona un tipo de membresía.")
    private Long tipoCatalogoId;
    public Long getTipoCatalogoId(){return tipoCatalogoId;}
    public void setTipoCatalogoId(Long id){this.tipoCatalogoId=id;}

    @NotNull(message = "Ingresa la fecha de inicio.")
    @InicioMembresiaValido
    @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private LocalDate fechaInicio;

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getEntrenadorId() {
        return entrenadorId;
    }

    public void setEntrenadorId(Long entrenadorId) {
        this.entrenadorId = entrenadorId;
    }

    public TipoMembresia getTipo() {
        return tipo;
    }

    public void setTipo(TipoMembresia tipo) {
        this.tipo = tipo;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }
}
