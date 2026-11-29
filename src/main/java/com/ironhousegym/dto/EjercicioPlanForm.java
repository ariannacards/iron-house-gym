package com.ironhousegym.dto;
public class EjercicioPlanForm {
 private Long catalogoId;
 public Long getCatalogoId(){return catalogoId;}
 public void setCatalogoId(Long v){catalogoId=v;}
 private Integer series;
 public Integer getSeries(){return series;}
 public void setSeries(Integer v){series=v;}
 private Integer repeticiones;
 public Integer getRepeticiones(){return repeticiones;}
 public void setRepeticiones(Integer v){repeticiones=v;}
 private Integer descansoSegundos;
 public Integer getDescansoSegundos(){return descansoSegundos;}
 public void setDescansoSegundos(Integer v){descansoSegundos=v;}
 private String instrucciones;
 public String getInstrucciones(){return instrucciones;}
 public void setInstrucciones(String v){instrucciones=v;}
}
