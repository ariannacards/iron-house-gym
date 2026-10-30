package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class CatalogoServiceTest {
 TipoMembresiaCatalogoRepository tipos;
 MovimientoService movimientos;
 TipoMembresiaService servicio;
 TipoMembresiaCatalogo plan;
 @BeforeEach void preparar(){
 tipos=mock(TipoMembresiaCatalogoRepository.class);movimientos=mock(MovimientoService.class);
 servicio=new TipoMembresiaService(tipos,movimientos);
 plan=new TipoMembresiaCatalogo();plan.setNombre("Plan de 45 días");plan.setDuracionDias(45);plan.setPrecio(new BigDecimal("150.00"));plan.setActivo(true);
 }
 @Test void rechazaNombreDuplicado(){
 var existente=new TipoMembresiaCatalogo();existente.setId(9L);
 when(tipos.findByNombreIgnoreCase(plan.getNombre())).thenReturn(Optional.of(existente));
 assertThrows(IllegalArgumentException.class,()->servicio.guardar(plan));verify(tipos,never()).saveAndFlush(any());verifyNoInteractions(movimientos);
 }
 @Test void rechazaDuracionInvalida(){
 plan.setDuracionDias(0);assertThrows(IllegalArgumentException.class,()->servicio.guardar(plan));verifyNoInteractions(tipos,movimientos);
 }
 @Test void rechazaPrecioConMasDeDosDecimales(){
 plan.setPrecio(new BigDecimal("100.123"));assertThrows(IllegalArgumentException.class,()->servicio.guardar(plan));verifyNoInteractions(tipos,movimientos);
 }
 @Test void actualizacionMantieneRegistroYRespetaEstado(){
 plan.setId(4L);plan.setActivo(false);
 var existente=new TipoMembresiaCatalogo();existente.setId(4L);existente.setActivo(true);
 when(tipos.findById(4L)).thenReturn(Optional.of(existente));
 servicio.guardar(plan);assertFalse(existente.getActivo());assertEquals(45,existente.getDuracionDias());verify(movimientos).registrar(eq("TIPO_EDITADO"),anyString());
 }
 @Test void membresiaUsaDuracionCatalogoParaPlanPersonalizado(){
 var usuarios=mock(UsuarioRepository.class);var membresias=mock(MembresiaRepository.class);
 var servicioMembresias=new MembresiaService(membresias,usuarios,tipos);
 var cliente=new Usuario();cliente.setRol(Rol.CLIENTE);cliente.setActivo(true);
 var entrenador=new Usuario();entrenador.setRol(Rol.ENTRENADOR);entrenador.setActivo(true);
 plan.setId(5L);when(tipos.findById(5L)).thenReturn(Optional.of(plan));
 when(usuarios.findById(1L)).thenReturn(Optional.of(cliente));when(usuarios.findById(2L)).thenReturn(Optional.of(entrenador));
 when(membresias.save(any())).thenAnswer(i->i.getArgument(0));
 LocalDate inicio=LocalDate.now();var resultado=servicioMembresias.registrarDesdeCatalogo(1L,2L,5L,inicio);
 assertEquals(inicio.plusDays(45),resultado.getFechaVencimiento());assertSame(plan,resultado.getTipoCatalogo());assertNull(resultado.getTipo());
 }
 @Test void planInactivoNoSePuedeAsignar(){
 var usuarios=mock(UsuarioRepository.class);var membresias=mock(MembresiaRepository.class);
 var c=new Usuario();c.setRol(Rol.CLIENTE);c.setActivo(true);var e=new Usuario();e.setRol(Rol.ENTRENADOR);e.setActivo(true);
 when(usuarios.findById(1L)).thenReturn(Optional.of(c));when(usuarios.findById(2L)).thenReturn(Optional.of(e));
 plan.setActivo(false);when(tipos.findById(5L)).thenReturn(Optional.of(plan));
 assertThrows(IllegalArgumentException.class,()->new MembresiaService(membresias,usuarios,tipos).registrarDesdeCatalogo(1L,2L,5L,LocalDate.now()));
 verify(membresias,never()).save(any());
 }
}

