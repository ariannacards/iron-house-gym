package com.ironhousegym.service;
import com.ironhousegym.domain.RutinaVigencia;
import com.ironhousegym.entity.Rutina;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RutinaVigenciaTest {
    Rutina rutina(long id,String estado,LocalDateTime fecha){var r=new Rutina();r.setId(id);r.setEstado(estado);r.setPublicadaEn(fecha);return r;}
    @Test void RF38_ultimaPublicacionNoEsNecesariamenteElIdMasAlto(){var antes=rutina(9,"PUBLICADA",LocalDateTime.of(2026,1,1,8,0));var despues=rutina(2,"PUBLICADA",LocalDateTime.of(2026,2,1,8,0));assertSame(despues,RutinaVigencia.actual(List.of(antes,despues)).orElseThrow());}
    @Test void RF42_noConvierteBorradorEnActual(){assertTrue(RutinaVigencia.actual(List.of(rutina(99,"BORRADOR",LocalDateTime.now()))).isEmpty());}
    @Test void RF42_legadosSinFechaNoSeReescriben(){var r=rutina(1,"PUBLICADA",null);var otro=rutina(2,"PUBLICADA",null);assertSame(otro,RutinaVigencia.actual(List.of(r,otro)).orElseThrow());assertNull(r.getPublicadaEn());assertEquals("PUBLICADA",r.getEstado());}
}
