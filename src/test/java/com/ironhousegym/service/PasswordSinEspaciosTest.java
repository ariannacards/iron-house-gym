package com.ironhousegym.service;
import com.ironhousegym.validation.PoliticaPassword;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
class PasswordSinEspaciosTest {
 @ParameterizedTest(name="separador {index}") @ValueSource(strings={" ","\t","\n","\r","\u00a0","\u0085","\u1680","\u2003","\u2007","\u2028","\u2029","\u202f","\u205f","\u3000","\u200b","\ufeff"})
 void rechazaTodosSinRecortar(String separador){for(String valor:new String[]{separador+"Nubeazul!7","Nube"+separador+"azul!7","Nubeazul!7"+separador})assertEquals("La contraseña no debe contener espacios",PoliticaPassword.error(valor));}
 @Test void permiteUnicodeSinExigirComposicion(){assertNull(PoliticaPassword.error("trébolesjuntoalrío"));}
}
