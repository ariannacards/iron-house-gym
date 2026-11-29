package com.ironhousegym.service;
import com.ironhousegym.dto.*;
import com.ironhousegym.entity.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class BorradorEstabilizacionTest {
    @Test void filaVaciaNoImpideBorradorPeroImpidePublicar() {
        var catalogo=mock(CatalogoEjercicioService.class);var actor=new Usuario();actor.setCorreo("coach@example.test");
        when(catalogo.buscar("",actor.getCorreo())).thenReturn(List.of());
        var servicio=new AsistenteRutinaService(mock(EntrenamientoService.class),mock(EvaluacionClienteService.class),catalogo,JsonMapper.builder().build());
        var sesion=new SesionPlanForm();sesion.getEjercicios().add(new EjercicioPlanForm());
        assertTrue(servicio.validarEjercicios(actor,sesion,false).isEmpty());
        assertFalse(servicio.validarEjercicios(actor,sesion,true).isEmpty());
    }
    @Test void filaParcialNoSeDescartaNiSeInventanSeries() {
        var catalogo=mock(CatalogoEjercicioService.class);var actor=new Usuario();actor.setCorreo("coach@example.test");
        var ejercicio=mock(EjercicioCatalogo.class);when(ejercicio.getId()).thenReturn(5L);when(catalogo.buscar("",actor.getCorreo())).thenReturn(List.of(ejercicio));
        var servicio=new AsistenteRutinaService(mock(EntrenamientoService.class),mock(EvaluacionClienteService.class),catalogo,JsonMapper.builder().build());
        var sesion=new SesionPlanForm();var fila=new EjercicioPlanForm();fila.setCatalogoId(5L);sesion.getEjercicios().add(fila);
        assertTrue(servicio.validarEjercicios(actor,sesion,false).containsKey("ejercicios[0].series"));
        assertSame(fila,sesion.getEjercicios().getFirst());assertNull(fila.getSeries());
    }
    @Test void guardadoOmiteSoloFilasVaciasEnCopiaSinModificarFormulario() {
        var entrenamiento=mock(EntrenamientoService.class);var actor=new Usuario();
        var servicio=new AsistenteRutinaService(entrenamiento,mock(EvaluacionClienteService.class),mock(CatalogoEjercicioService.class),JsonMapper.builder().build());
        var datos=new RutinaForm();var sesion=new SesionPlanForm();sesion.setNombre("Día 1");sesion.getEjercicios().add(new EjercicioPlanForm());datos.getSesiones().add(sesion);
        when(entrenamiento.guardarRutina(eq(actor),eq(2L),any())).thenAnswer(i->{RutinaForm f=i.getArgument(2);assertTrue(f.getSesiones().getFirst().getEjercicios().isEmpty());return new Rutina();});
        servicio.guardar(actor,2L,datos,false);
        assertEquals(1,datos.getSesiones().getFirst().getEjercicios().size());verify(entrenamiento,never()).publicar(any(),any());
    }
}
