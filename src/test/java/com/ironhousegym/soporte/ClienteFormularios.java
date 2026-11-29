package com.ironhousegym.soporte;
import com.ironhousegym.entity.EjercicioRutina;
import com.ironhousegym.dto.*;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;
public final class ClienteFormularios {
 private ClienteFormularios(){}
 public static SesionForm realizado(EjercicioRutina e){var f=new SesionForm();f.setFecha(LocalDate.now());f.setTokenRegistro(UUID.randomUUID().toString());f.setSesionPlanId(e.getSesionPlan().getId());f.setFinalizar(true);var x=new SerieRealForm();x.setEjercicioId(e.getId());x.setNumero(1);x.setRepeticiones(12);x.setPeso(new BigDecimal("20.125"));f.getSeries().add(x);return f;}
}
