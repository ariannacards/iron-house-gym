package com.ironhousegym.dto;

import java.util.ArrayList;
import java.util.List;

/** Entrada de un paso. No recibe el propietario, estado ni identificador de la rutina. */
public class PasoRutinaForm {
    private String titulo;
    private String objetivo;
    private Long evaluacionId;
    private String programa;
    private String sesionesJson;
    private List<SesionPlanForm> sesiones = new ArrayList<>();
    private List<EjercicioPlanForm> ejercicios = new ArrayList<>();
    public String getTitulo() { return titulo; }
    public void setTitulo(String v) { titulo=v; }
    public String getObjetivo() { return objetivo; }
    public void setObjetivo(String v) { objetivo=v; }
    public Long getEvaluacionId() { return evaluacionId; }
    public void setEvaluacionId(Long v) { evaluacionId=v; }
    public String getPrograma() { return programa; }
    public void setPrograma(String v) { programa=v; }
    public String getSesionesJson() { return sesionesJson; }
    public void setSesionesJson(String v) { sesionesJson=v; }
    public List<SesionPlanForm> getSesiones() { return sesiones; }
    public void setSesiones(List<SesionPlanForm> v) { sesiones=v; }
    public List<EjercicioPlanForm> getEjercicios() { return ejercicios; }
    public void setEjercicios(List<EjercicioPlanForm> v) { ejercicios=v; }
}
