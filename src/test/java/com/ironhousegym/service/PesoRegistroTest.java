package com.ironhousegym.service;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class PesoRegistroTest {
 @Test void decimalExacto(){assertEquals(new BigDecimal("20.125"),BitacoraClienteService.peso(new BigDecimal("20.125")));}
 @Test void nuloEsNoInformado(){assertNull(BitacoraClienteService.peso(null));}
 @Test void negativoRechazado(){assertThrows(IllegalArgumentException.class,()->BitacoraClienteService.peso(new BigDecimal("-1")));}
 @Test void precisionExcesivaRechazada(){assertThrows(IllegalArgumentException.class,()->BitacoraClienteService.peso(new BigDecimal("1.0001")));}
 @Test void noRedondea(){assertEquals(new BigDecimal("20.1250"),BitacoraClienteService.peso(new BigDecimal("20.1250")));}
 @Test void fueraDePrecisionSql(){assertThrows(IllegalArgumentException.class,()->BitacoraClienteService.peso(new BigDecimal("10000000000000000")));}
}
