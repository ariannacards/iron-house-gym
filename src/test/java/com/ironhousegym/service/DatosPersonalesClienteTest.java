package com.ironhousegym.service;

import com.ironhousegym.domain.DatosPersonalesCliente;
import com.ironhousegym.domain.FechaInicioMembresia;
import com.ironhousegym.dto.RegistroClienteWizardDTO;
import com.ironhousegym.dto.ClienteEdicionDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalDate;
import jakarta.validation.Validation;
import static org.junit.jupiter.api.Assertions.*;

class DatosPersonalesClienteTest {
    @ParameterizedTest
    @ValueSource(strings={"98765432","9876543210","887654321","98765A321","98765#321"," 987654321","987654321 ","987 65432","９８７６５４３２１"})
    void celularInvalidoRechazado(String celular) {
        assertThrows(IllegalArgumentException.class, () -> DatosPersonalesCliente.validar(LocalDate.of(2000,1,1), celular, true));
    }
    @Test void celularSeConservaComoTexto() {
        assertDoesNotThrow(() -> DatosPersonalesCliente.validar(LocalDate.of(2000,1,1), "912345678", true));
    }
    @Test void futuroRechazadoYHoyAceptado() {
        var hoy=FechaInicioMembresia.hoy();
        assertThrows(IllegalArgumentException.class, () -> DatosPersonalesCliente.validar(hoy.plusDays(1), "912345678", true));
        assertDoesNotThrow(() -> DatosPersonalesCliente.validar(hoy, "912345678", true));
    }
    @Test void datosFaltantesSoloPermitidosParaCompletarHistoricos() {
        assertThrows(IllegalArgumentException.class, () -> DatosPersonalesCliente.validar(null, null, true));
        assertDoesNotThrow(() -> DatosPersonalesCliente.validar(null, null, false));
        assertNull(DatosPersonalesCliente.edad(null));
    }
    @Test void edadCambiaEnCumpleaniosSinAlmacenarse() {
        LocalDate fecha=LocalDate.of(2000,11,24);
        assertEquals(25,DatosPersonalesCliente.edad(fecha,LocalDate.of(2026,11,23)));
        assertEquals(26,DatosPersonalesCliente.edad(fecha,LocalDate.of(2026,11,24)));
        assertEquals(26,DatosPersonalesCliente.edad(fecha,LocalDate.of(2026,11,25)));
        assertNull(DatosPersonalesCliente.edad(fecha,LocalDate.of(1999,1,1)));
    }
    @Test void edadBisiestaConsistenteConPeriod() {
        assertEquals(22,DatosPersonalesCliente.edad(LocalDate.of(2004,2,29),LocalDate.of(2027,2,28)));
        assertEquals(23,DatosPersonalesCliente.edad(LocalDate.of(2004,2,29),LocalDate.of(2027,3,1)));
    }
    @Test void dtoAltaExigeNuevosCamposYEdicionAdmiteAusentes() {
        try(var factory=Validation.buildDefaultValidatorFactory()) {
            var validator=factory.getValidator();
            var alta=new RegistroClienteWizardDTO();
            var campos=validator.validate(alta).stream().map(v->v.getPropertyPath().toString()).toList();
            assertTrue(campos.contains("fechaNacimiento"));assertTrue(campos.contains("celular"));
            var edicion=new ClienteEdicionDTO();edicion.setNombre("Cliente Historico");edicion.setDocumento("12345678");edicion.setCorreo("cliente@example.test");
            assertTrue(validator.validate(edicion).isEmpty());
        }
    }
}
