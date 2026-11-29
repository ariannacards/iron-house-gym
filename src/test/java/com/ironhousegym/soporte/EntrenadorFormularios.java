package com.ironhousegym.soporte;
import com.ironhousegym.dto.*;
import java.util.UUID;
public final class EntrenadorFormularios {
 private EntrenadorFormularios(){}
 public static EvaluacionForm evaluacion(){var f=new EvaluacionForm();f.setObjetivos("Mejorar fuerza y técnica");f.setExperiencia("Principiante");f.setObservaciones("Sesiones progresivas");return f;}
 public static CatalogoEjercicioForm ejercicio(){var f=new CatalogoEjercicioForm();f.setNombre("Sentadilla "+UUID.randomUUID());f.setDescripcion("Ejercicio general de fuerza");f.setInstrucciones("Mantener el movimiento controlado");return f;}
 public static RutinaForm rutina(Long evaluacion,Long catalogo){var f=new RutinaForm();f.setTitulo("Plan de fuerza inicial");f.setEvaluacionId(evaluacion);f.setPrograma("BUILD");f.setPublicar(false);var s=new SesionPlanForm();s.setNombre("Día de fuerza");var e=new EjercicioPlanForm();e.setCatalogoId(catalogo);e.setSeries(3);e.setRepeticiones(12);e.setDescansoSegundos(60);e.setInstrucciones("Realizar tres series controladas");s.getEjercicios().add(e);f.getSesiones().add(s);return f;}
}
