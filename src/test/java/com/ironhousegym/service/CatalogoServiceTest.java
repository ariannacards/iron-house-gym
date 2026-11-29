package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class CatalogoServiceTest {
 TipoMembresiaCatalogoRepository tipos;
 MovimientoService movimientos;
 MembresiaRepository contratos;
 TipoMembresiaService servicio;
 TipoMembresiaCatalogo plan;
 @BeforeEach void preparar(){
 tipos=mock(TipoMembresiaCatalogoRepository.class);movimientos=mock(MovimientoService.class);
 contratos=mock(MembresiaRepository.class);servicio=new TipoMembresiaService(tipos,movimientos,contratos);
 plan=new TipoMembresiaCatalogo();plan.setNombre("Plan de 45 días");plan.setDuracionDias(45);plan.setPrecio(new BigDecimal("150.00"));plan.setActivo(true);
 }
 @Test void rechazaNombreDuplicado(){
 var existente=new TipoMembresiaCatalogo();existente.setId(9L);
 when(tipos.findByNombreIgnoreCase(plan.getNombre())).thenReturn(Optional.of(existente));
 assertThrows(IllegalArgumentException.class,()->servicio.guardar(plan));verify(tipos,never()).saveAndFlush(any());verifyNoInteractions(movimientos);
 }
 @Test void RF13_editarCatalogoConservaCondicionesConocidasSinCambiarContrato(){
  var anterior=new TipoMembresiaCatalogo();anterior.setId(4L);anterior.setNombre("Plan anterior");anterior.setDuracionDias(30);anterior.setPrecio(new BigDecimal("90.00"));anterior.setActivo(true);
  var historica=new Membresia();historica.setId(10L);historica.setTipoCatalogo(anterior);historica.setEstado(EstadoMembresia.DADA_DE_BAJA);historica.setFechaInicio(LocalDate.of(2026,1,1));historica.setFechaVencimiento(LocalDate.of(2026,1,30));
  when(tipos.findById(4L)).thenReturn(Optional.of(anterior));when(contratos.findByTipoCatalogo_Id(4L)).thenReturn(List.of(historica));
  plan.setId(4L);servicio.guardar(plan);
  assertEquals("Plan anterior",historica.getNombrePlan());assertEquals(new BigDecimal("90.00"),historica.getPrecioPlan());assertEquals(30,historica.getDuracionPlan());
  assertEquals(EstadoMembresia.DADA_DE_BAJA,historica.getEstado());assertEquals(LocalDate.of(2026,1,30),historica.getFechaVencimiento());assertEquals(10L,historica.getId());
  assertEquals("CONSERVADO_ANTES_EDICION_PLAN",historica.getDatosPlanOrigen());assertEquals(plan.getNombre(),anterior.getNombre());
 }
 @Test void listadoConservaPlanesActivosEInactivosYOrdenDelRepositorio() {
  var otro=new TipoMembresiaCatalogo();otro.setNombre("Plan Anual");otro.setActivo(false);
  when(tipos.findAllByOrderByIdAsc()).thenReturn(List.of(plan,otro));
  assertEquals(List.of(plan,otro),servicio.listar("   "));
  verifyNoInteractions(movimientos);
 }
 @Test void busquedaConservaNormalizacionYCoincidenciaParcial() {
  var otro=new TipoMembresiaCatalogo();otro.setNombre("Plan Anual");
  when(tipos.findAllByOrderByIdAsc()).thenReturn(List.of(plan,otro));
  assertEquals(List.of(plan),servicio.listar("  DE 45  "));
  assertEquals(List.of(otro),servicio.listar("aNuAl"));
  verifyNoInteractions(movimientos);
 }
 @Test void busquedaSinCoincidenciasNoModificaCatalogo() {
  when(tipos.findAllByOrderByIdAsc()).thenReturn(List.of(plan));
  assertTrue(servicio.listar("inexistente").isEmpty());
  verify(tipos,never()).saveAndFlush(any());
  verify(tipos,never()).save(any());
  verifyNoInteractions(movimientos);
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
 var servicioMembresias=new MembresiaService(membresias,usuarios,tipos,mock(MovimientoService.class),mock(AsignacionClienteRepository.class));
 var cliente=new Usuario();cliente.setRol(Rol.CLIENTE);cliente.setActivo(true);
 var entrenador=new Usuario();entrenador.setRol(Rol.ENTRENADOR);entrenador.setActivo(true);
 plan.setId(5L);when(tipos.findById(5L)).thenReturn(Optional.of(plan));
 when(usuarios.bloquearCliente(1L)).thenReturn(Optional.of(cliente));when(usuarios.findById(2L)).thenReturn(Optional.of(entrenador));
 when(membresias.save(any())).thenAnswer(i->i.getArgument(0));
 LocalDate inicio=LocalDate.now();var resultado=servicioMembresias.registrarDesdeCatalogo(1L,2L,5L,inicio);
 assertEquals(inicio.plusDays(44),resultado.getFechaVencimiento());assertSame(plan,resultado.getTipoCatalogo());assertNull(resultado.getTipo());
 }
 @Test void planInactivoNoSePuedeAsignar(){
 var usuarios=mock(UsuarioRepository.class);var membresias=mock(MembresiaRepository.class);
 var c=new Usuario();c.setRol(Rol.CLIENTE);c.setActivo(true);var e=new Usuario();e.setRol(Rol.ENTRENADOR);e.setActivo(true);
 when(usuarios.bloquearCliente(1L)).thenReturn(Optional.of(c));when(usuarios.findById(2L)).thenReturn(Optional.of(e));
 plan.setActivo(false);when(tipos.findById(5L)).thenReturn(Optional.of(plan));
 assertThrows(IllegalArgumentException.class,()->new MembresiaService(membresias,usuarios,tipos,mock(MovimientoService.class),mock(AsignacionClienteRepository.class)).registrarDesdeCatalogo(1L,2L,5L,LocalDate.now()));
 verify(membresias,never()).save(any());
 }
}

