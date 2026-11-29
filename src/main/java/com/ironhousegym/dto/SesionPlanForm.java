package com.ironhousegym.dto;
public class SesionPlanForm {
 private String nombre;
 public String getNombre(){return nombre;}
 public void setNombre(String v){nombre=v;}
 private java.util.List<EjercicioPlanForm> ejercicios = new java.util.ArrayList<>();
 public java.util.List<EjercicioPlanForm> getEjercicios(){return ejercicios;}
 public void setEjercicios(java.util.List<EjercicioPlanForm> v){ejercicios=v;}
}
