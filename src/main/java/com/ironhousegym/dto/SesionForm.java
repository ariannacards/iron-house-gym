package com.ironhousegym.dto;

public class SesionForm {
    
    private Long id;
    
    private java.time.LocalDate fecha;
    
    private String observaciones;
    
    private String resultados;
    
    private Boolean finalizar;
    public Long getId(){return id;}
    public void setId(Long value){this.id=value;}
    public java.time.LocalDate getFecha(){return fecha;}
    public void setFecha(java.time.LocalDate value){this.fecha=value;}
    public String getObservaciones(){return observaciones;}
    public void setObservaciones(String value){this.observaciones=value;}
    public String getResultados(){return resultados;}
    public void setResultados(String value){this.resultados=value;}
    public Boolean getFinalizar(){return finalizar;}
    public void setFinalizar(Boolean value){this.finalizar=value;}
}
