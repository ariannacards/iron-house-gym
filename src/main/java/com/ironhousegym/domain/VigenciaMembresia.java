package com.ironhousegym.domain;
import java.time.LocalDate;
import com.ironhousegym.entity.EstadoMembresia;
/** Días naturales, inicio y último día incluidos. No recalcula fechas históricas. */
public final class VigenciaMembresia {
 private VigenciaMembresia(){}
 public static LocalDate vencimiento(LocalDate inicio,Integer dias){
  if(inicio==null)throw new IllegalArgumentException("Selecciona la fecha de inicio.");
  if(dias==null || dias<1)throw new IllegalArgumentException("La duración del catálogo debe ser mayor que cero.");
  return inicio.plusDays(dias-1L);
 }
 public static EstadoMembresia estado(EstadoMembresia registrado,LocalDate fin,LocalDate hoy){
  return registrado==EstadoMembresia.VIGENTE && fin!=null && hoy.isAfter(fin)?EstadoMembresia.VENCIDA:registrado;
 }
}
