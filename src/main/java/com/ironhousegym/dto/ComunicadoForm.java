package com.ironhousegym.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class ComunicadoForm {
    @NotBlank(message = "Ingresa el título del comunicado.")
    @Size(max = 120, message = "El título admite hasta 120 caracteres.")
    private String titulo;
    @NotBlank(message = "Ingresa el contenido del comunicado.")
    @Size(max = 5000, message = "El contenido admite hasta 5000 caracteres.")
    private String contenido;
    @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private LocalDate fechaReferencia;
    public String getTitulo() { return titulo; }
    public void setTitulo(String value) { titulo = value; }
    public String getContenido() { return contenido; }
    public void setContenido(String value) { contenido = value; }
    public LocalDate getFechaReferencia() { return fechaReferencia; }
    public void setFechaReferencia(LocalDate value) { fechaReferencia = value; }
}
