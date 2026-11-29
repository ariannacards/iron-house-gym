package com.ironhousegym.dto;
import com.ironhousegym.entity.EjercicioRutina;
import java.util.List;
public record SesionPlanVista(String nombre,List<EjercicioRutina> ejercicios){}
