package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ResumenMembresiaTest {
 @Test void usaDiasIncluidosYNoRealizaEscrituras(){
  var usuarios=mock(UsuarioRepository.class);var tipos=mock(TipoMembresiaCatalogoRepository.class);
  var membresias=mock(MembresiaRepository.class);var movimientos=mock(MovimientoService.class);
  var cliente=new Usuario();cliente.setId(6L);cliente.setNombre("Cliente");cliente.setRol(Rol.CLIENTE);
  var entrenador=new Usuario();entrenador.setId(3L);entrenador.setNombre("Entrenador");entrenador.setRol(Rol.ENTRENADOR);
  var tipo=new TipoMembresiaCatalogo();tipo.setId(1L);tipo.setNombre("Mensual");tipo.setActivo(true);tipo.setDuracionDias(30);
  when(usuarios.findById(6L)).thenReturn(Optional.of(cliente));when(usuarios.findById(3L)).thenReturn(Optional.of(entrenador));when(tipos.findById(1L)).thenReturn(Optional.of(tipo));
  var servicio=new MembresiaService(membresias,usuarios,tipos,movimientos,null);var inicio=com.ironhousegym.domain.FechaInicioMembresia.hoy();
  var resumen=servicio.previsualizar(6L,1L,3L,inicio);assertEquals(inicio.plusDays(29),resumen.fechaVencimiento());assertEquals(30,resumen.duracionDias());
  verifyNoInteractions(membresias,movimientos);verify(usuarios,never()).bloquearCliente(any());
 }
}
