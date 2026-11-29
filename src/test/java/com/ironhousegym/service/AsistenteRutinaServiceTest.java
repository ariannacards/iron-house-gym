package com.ironhousegym.service;
import com.ironhousegym.dto.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AsistenteRutinaServiceTest {
 private final AsistenteRutinaService s=new AsistenteRutinaService(mock(EntrenamientoService.class),mock(EvaluacionClienteService.class),mock(CatalogoEjercicioService.class),JsonMapper.builder().build());
 private SesionPlanForm dia(String n){var d=new SesionPlanForm();d.setNombre(n);var e=new EjercicioPlanForm();e.setCatalogoId(n.equals("Superior")?1L:2L);d.getEjercicios().add(e);return d;}
 @Test void reordenarSesionesConservaSusEjercicios(){
  var r=new RutinaForm();r.getSesiones().addAll(List.of(dia("Superior"),dia("Inferior")));var f=new PasoRutinaForm();f.setSesionesJson("[{\"indiceOriginal\":1,\"nombre\":\"Día 1\"},{\"indiceOriginal\":0,\"nombre\":\"Día 2\"}]");s.ordenar(r,f);
  assertEquals(2L,r.getSesiones().getFirst().getEjercicios().getFirst().getCatalogoId());assertEquals(1L,r.getSesiones().getLast().getEjercicios().getFirst().getCatalogoId());
 }
 @Test void noAceptaIndicesDuplicadosNiFueraDeRango(){
  var r=new RutinaForm();r.getSesiones().add(dia("Superior"));var f=new PasoRutinaForm();
  for(String json:List.of("[{\"indiceOriginal\":8,\"nombre\":\"No\"}]","[{\"indiceOriginal\":0,\"nombre\":\"A\"},{\"indiceOriginal\":0,\"nombre\":\"B\"}]")){f.setSesionesJson(json);assertThrows(IllegalArgumentException.class,()->s.ordenar(r,f));}
 }
 @Test void identidadYNombresTienenValidacionesCortas(){var r=new RutinaForm();assertTrue(s.validarIdentidad(r).containsKey("titulo"));r.setTitulo("Fuerza");r.setObjetivo("x".repeat(501));assertTrue(s.validarIdentidad(r).containsKey("objetivo"));r.getSesiones().addAll(List.of(dia("Superior"),dia("Superior")));assertTrue(s.validarSesiones(r).containsKey("sesiones[1].nombre"));}
 @Test void copiarFormularioNoComparteListasMutables(){var r=new RutinaForm();r.getSesiones().add(dia("Superior"));var copia=s.copiar(r);copia.getSesiones().clear();assertEquals(1,r.getSesiones().size());}
}
