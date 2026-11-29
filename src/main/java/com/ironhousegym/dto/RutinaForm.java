package com.ironhousegym.dto;

public class RutinaForm {
    
    private Long id;
    
    private String titulo;
    
    private String objetivo;
    
    private String evaluacion;
    
    private String programa;
    
    private String ejercicios;
    
    private Boolean publicar;
    public Long getId(){return id;}
    public void setId(Long value){this.id=value;}
    public String getTitulo(){return titulo;}
    public void setTitulo(String value){this.titulo=value;}
    public String getObjetivo(){return objetivo;}
    public void setObjetivo(String value){this.objetivo=value;}
    public String getEvaluacion(){return evaluacion;}
    public void setEvaluacion(String value){this.evaluacion=value;}
    public String getPrograma(){return programa;}
    public void setPrograma(String value){this.programa=value;}
    public String getEjercicios(){return ejercicios;}
    public void setEjercicios(String value){this.ejercicios=value;}
    public Boolean getPublicar(){return publicar;}
    public void setPublicar(Boolean value){this.publicar=value;}
 private Long evaluacionId;
 private java.util.List<SesionPlanForm> sesiones = new java.util.ArrayList<>();
 public Long getEvaluacionId(){return evaluacionId;}
 public void setEvaluacionId(Long v){evaluacionId=v;}
 public java.util.List<SesionPlanForm> getSesiones(){return sesiones;}
 public void setSesiones(java.util.List<SesionPlanForm> v){sesiones=v;}
}
