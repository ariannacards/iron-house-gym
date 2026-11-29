package com.ironhousegym.service;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ComparacionResumenTest {
 private final LocalDate dia=LocalDate.of(2026,11,1);
 private ResumenClienteService.Punto punto(long id,int fecha,BigDecimal peso){return new ResumenClienteService.Punto(dia.plusDays(fecha),id,"Ejercicio "+id,2,16,peso);}
 private ResumenClienteService.Resumen resumen(List<ResumenClienteService.Punto> p){return new ResumenClienteService.Resumen(dia,dia.plusDays(30),0,0,0,0,p,false);}
 @Test void comparaSoloMismoIdentificadorEnFechasDistintas(){
  var r=resumen(List.of(punto(1,4,BigDecimal.TEN),punto(2,1,BigDecimal.ONE),punto(1,0,null)));
  var lista=r.comparaciones();assertEquals(1,lista.size());assertEquals(1L,lista.getFirst().ejercicioId());assertEquals(dia,lista.getFirst().inicial().fecha());assertEquals(dia.plusDays(4),lista.getFirst().ultimo().fecha());assertNull(lista.getFirst().inicial().pesoMaximo());
 }
 @Test void mismaFechaOUnSoloRegistroNoSonComparables(){assertTrue(resumen(List.of(punto(1,0,null),punto(1,0,null),punto(2,1,null))).comparaciones().isEmpty());}
 @Test void vacioNoInventaComparaciones(){assertTrue(resumen(List.of()).comparaciones().isEmpty());}
}
