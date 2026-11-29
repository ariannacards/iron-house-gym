package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class HistorialPaginadoTest {
 final SesionEntrenamientoRepository repositorio=mock(SesionEntrenamientoRepository.class);
 final EntrenamientoService servicio=new EntrenamientoService(null,null,null,null,repositorio,null,null,null,null);
 Usuario cliente(){var c=new Usuario();c.setId(6L);return c;}
 @Test void rechazaRangoInvertidoAntesDeConsultar(){
  assertThrows(IllegalArgumentException.class,()->servicio.historialFiltrado(cliente(),LocalDate.of(2026,11,21),LocalDate.of(2026,11,1),"",0,20));verifyNoInteractions(repositorio);
 }
 @Test void rechazaEstadoInventadoAntesDeConsultar(){
  assertThrows(IllegalArgumentException.class,()->servicio.historialFiltrado(cliente(),null,null,"APROBADO",0,20));verifyNoInteractions(repositorio);
 }
 @Test void limitaPaginaYTamanos(){
  assertThrows(IllegalArgumentException.class,()->servicio.historialFiltrado(cliente(),null,null,"",-1,20));
  assertThrows(IllegalArgumentException.class,()->servicio.historialFiltrado(cliente(),null,null,"",0,101));verifyNoInteractions(repositorio);
 }
 @Test void ordenYPaginacionSonDeterministas(){
  when(repositorio.findAll(any(org.springframework.data.jpa.domain.Specification.class),any(Pageable.class))).thenReturn(Page.empty());
  servicio.historialFiltrado(cliente(),null,null,"COMPLETADO",2,10);
  var p=org.mockito.ArgumentCaptor.forClass(Pageable.class);verify(repositorio).findAll(any(org.springframework.data.jpa.domain.Specification.class),p.capture());
  assertEquals(2,p.getValue().getPageNumber());assertEquals(10,p.getValue().getPageSize());
  assertEquals(Sort.Direction.DESC,p.getValue().getSort().getOrderFor("fecha").getDirection());
  assertEquals(Sort.Direction.DESC,p.getValue().getSort().getOrderFor("id").getDirection());
 }
}
