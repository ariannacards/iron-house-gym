package com.ironhousegym.entity;
public enum ProgramaBExperience {
 BUILD("Build"), BALANCE("Balance"), BURN("Burn"), BREATHE("Breathe");
 private final String etiqueta; ProgramaBExperience(String etiqueta){this.etiqueta=etiqueta;}
 public String getEtiqueta(){return etiqueta;}
 public static ProgramaBExperience validar(String valor){
  if(valor!=null)for(var p:values())if(p.name().equalsIgnoreCase(valor.trim()))return p;
  throw new IllegalArgumentException("Selecciona un programa válido: Build, Balance, Burn o Breathe.");
 }
}
