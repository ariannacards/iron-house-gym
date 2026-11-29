package com.ironhousegym.dto;

import com.ironhousegym.entity.Rol;
import java.time.LocalDate;
import java.util.List;

/** Vista de solo lectura: no transporta entidades, correos, documentos ni secretos. */
public record PanelInicioDTO(String nombre, Rol rol, List<Indicador> indicadores,
        List<Solicitud> solicitudesRecientes, RutinaResumen rutina,
        EntrenamientoResumen ultimoEntrenamiento, MembresiaResumen membresia,
        boolean progresoDisponible) {
    public PanelInicioDTO {
        indicadores = List.copyOf(indicadores);
        solicitudesRecientes = List.copyOf(solicitudesRecientes);
    }
    public record Indicador(String clave, String etiqueta, long valor, String detalle, String ruta) {}
    public record Solicitud(Long id, String codigo, String cliente, LocalDate fecha, String estado) {}
    public record RutinaResumen(Long id, String titulo, String programa) {}
    public record EntrenamientoResumen(Long id, LocalDate fecha, String rutina, String sesionPlanificada) {
        public EntrenamientoResumen(Long id,LocalDate fecha,String rutina) { this(id,fecha,rutina,null); }
    }
    public record MembresiaResumen(Long id, String plan, String estado, LocalDate inicio, LocalDate vencimiento) {}
}
