package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.dto.RegistroUsuarioDTO;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class RecepcionReglasTest {
 @ParameterizedTest @CsvSource({"2023-01-31,30,2023-03-01","2024-02-28,2,2024-02-29","2024-12-31,1,2024-12-31"})
 void duracionCatalogoEnDiasIncluyeInicioYUltimoDia(String fecha,int dias,String esperado){
  assertEquals(LocalDate.parse(esperado),com.ironhousegym.domain.VigenciaMembresia.vencimiento(LocalDate.parse(fecha),dias));
 }
 @Test void venceSoloDespuesDelUltimoDia(){var m=new Membresia();m.setFechaVencimiento(LocalDate.now());assertEquals(EstadoMembresia.VIGENTE,m.getEstado());}
 @Test void fechaSuperadaSeConsultaComoVencida(){var m=new Membresia();m.setFechaVencimiento(LocalDate.now().minusDays(1));assertEquals(EstadoMembresia.VENCIDA,m.getEstado());}
 @Test void bajaNoSeConvierteEnVencida(){var m=new Membresia();m.setFechaVencimiento(LocalDate.now().minusYears(1));m.setEstado(EstadoMembresia.DADA_DE_BAJA);assertEquals(EstadoMembresia.DADA_DE_BAJA,m.getEstado());}
 @Test void nombreClienteVacioNoSeGuarda(){
  var repo=mock(UsuarioRepository.class);var service=new UsuarioService(repo,new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder());
  var d=new RegistroUsuarioDTO();d.setRol(Rol.CLIENTE);d.setCorreo("cliente@ejemplo.test");d.setDocumento("DOC-123");d.setNombre("  ");
  assertThrows(IllegalArgumentException.class,()->service.registrarCliente(d));verify(repo,never()).save(any());
 }
}
