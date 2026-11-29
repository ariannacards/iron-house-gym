package com.ironhousegym.dto;
import java.math.BigDecimal;
public class SerieRealForm {
 private Long ejercicioId; private Integer numero; private Integer repeticiones; private BigDecimal peso; private String observaciones;
 public Long getEjercicioId(){return ejercicioId;} public void setEjercicioId(Long v){ejercicioId=v;}
 public Integer getNumero(){return numero;} public void setNumero(Integer v){numero=v;}
 public Integer getRepeticiones(){return repeticiones;} public void setRepeticiones(Integer v){repeticiones=v;}
 public BigDecimal getPeso(){return peso;} public void setPeso(BigDecimal v){peso=v==null?null:new BigDecimal(v.stripTrailingZeros().toPlainString());}
 public String getObservaciones(){return observaciones;} public void setObservaciones(String v){observaciones=v;}
}
