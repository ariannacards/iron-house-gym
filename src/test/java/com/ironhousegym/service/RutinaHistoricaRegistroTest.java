package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RutinaHistoricaRegistroTest {
 @Test void RF43_rutinaAnteriorSeConsultaPeroNoIniciaNuevoRegistro(){
  var usuarios=mock(UsuarioRepository.class);var rutinas=mock(RutinaRepository.class);var membresias=mock(MembresiaRepository.class);
  var c=new Usuario();c.setId(1L);c.setRol(Rol.CLIENTE);c.setActivo(true);when(usuarios.findById(1L)).thenReturn(Optional.of(c));
  var vieja=new Rutina();vieja.setId(2L);vieja.setCliente(c);vieja.setEstado("PUBLICADA");
  var actual=new Rutina();actual.setId(3L);actual.setCliente(c);actual.setEstado("PUBLICADA");
  when(rutinas.findById(2L)).thenReturn(Optional.of(vieja));when(rutinas.findByCliente_IdAndEstadoOrderByIdDesc(1L,"PUBLICADA")).thenReturn(List.of(actual,vieja));
  var service=new BitacoraClienteService(usuarios,membresias,rutinas,mock(SesionPlanificadaRepository.class),mock(EjercicioRutinaRepository.class),mock(SesionEntrenamientoRepository.class),mock(ResultadoSerieRepository.class),mock(MovimientoService.class));
  assertSame(vieja,service.propia(c,2L));
  var ex=assertThrows(IllegalArgumentException.class,()->service.nuevo(c,2L,null));
  assertTrue(ex.getMessage().contains("anterior"));verifyNoInteractions(membresias);
 }
}
