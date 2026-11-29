package com.ironhousegym.dto;

public class SesionForm {
    private String seriesJson;
    public String getSeriesJson(){return seriesJson;}
    public void setSeriesJson(String value){seriesJson=value;}
    private Long sesionPlanId;
    private String tokenRegistro;
    private java.util.List<SerieRealForm> series = new java.util.ArrayList<>();
    public Long getSesionPlanId(){return sesionPlanId;} public void setSesionPlanId(Long v){sesionPlanId=v;}
    public String getTokenRegistro(){return tokenRegistro;} public void setTokenRegistro(String v){tokenRegistro=v;}
    public java.util.List<SerieRealForm> getSeries(){return series;} public void setSeries(java.util.List<SerieRealForm> v){series=v;}
    
    private Long id;
    
    @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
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
