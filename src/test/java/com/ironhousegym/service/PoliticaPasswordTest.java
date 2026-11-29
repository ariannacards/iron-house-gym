package com.ironhousegym.service;
import com.ironhousegym.validation.PoliticaPassword;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
class PoliticaPasswordTest {
 @Test void fronteraNueveYDiez(){assertEquals("La contraseña debe tener al menos 10 caracteres",PoliticaPassword.error("Nubeazul!"));assertNull(PoliticaPassword.error("Nubeazul!7"));}
 @Test void diezDigitosNoOmitenLaListaNiPatrones(){assertNotNull(PoliticaPassword.error("1234567890"));assertNotNull(PoliticaPassword.error("1111111111"));}
 @Test void erroresSinTerminologiaTecnica(){assertEquals("La contraseña es demasiado larga. Usa una más corta.",PoliticaPassword.error("n".repeat(73)));}
 @Test void aceptaDiezCaracteresSinComposicionObligatoria(){assertNull(PoliticaPassword.error("Nubeazul!7"));}
 @Test void rechazaNueveCaracteresYDaMensajeClaro(){assertEquals("La contraseña debe tener al menos 10 caracteres",PoliticaPassword.error("Nubeazul!"));}
 @Test void rechazaSecuenciaYRepeticionDeDiez(){assertNotNull(PoliticaPassword.error("1234567890"));assertNotNull(PoliticaPassword.error("1111111111"));}
 @Test void noExponeLimiteTecnicoEnMensaje(){assertEquals("La contraseña es demasiado larga. Usa una más corta.",PoliticaPassword.error("Nubeazul!7".repeat(9)));}

 @ParameterizedTest(name="rechazo caso {index}")
 @ValueSource(strings={"111111","1234678","12345678","1234567890","111111111111111","Password123!","password123456789","abcabcabcabcabc","123456789012345","qwertyuiopasdfgh","Iron House Gym2026!","1qaz2wsx3edc4rfv"})
 void rechazaDebiles(String valor){assertNotNull(PoliticaPassword.error(valor));}
 @ParameterizedTest(name="aceptacion caso {index}")
 @ValueSource(strings={"Nubesdeotoño!","micaféaladodelrío","sinnumerosnisignosbajolaluna","Unfarocercadelmar","Mis🌷crecenjuntoallago"})
 void aceptaFrases(String valor){assertNull(PoliticaPassword.error(valor));}
 @Test void cuentaPuntosUnicodeNoUnidadesUtf16(){assertNotNull(PoliticaPassword.error("🌷🌻🌼🌺🌹🍀🌴🌵🌲"));}
 @Test void normalizaAntesDeContar(){assertNull(PoliticaPassword.error("Nubesdeoton\u0303o!"));}
 @Test void limiteDeBytesSinTruncar(){String base="la-brisa-mueve-las-hojas-sin-prisa-y-el-faro-ilumina-mi-camino";String s=(base+"-bajo-cielo-azul").substring(0,72);assertNull(PoliticaPassword.error(s));assertNotNull(PoliticaPassword.error(s+"x"));}
 @Test void aceptaSesentaYCuatroAscii(){String s="la-brisa-mueve-las-hojas-sin-prisa-y-el-faro-ilumina-mi-camino-hoy!".substring(0,64);assertEquals(64,s.length());assertNull(PoliticaPassword.error(s));}
 @Test void unicodeDeMasDe72BytesNoSeTrunca(){assertNotNull(PoliticaPassword.error("🌷🌻🌼🌺🌹🍀🌴🌵🌲🌳🌱🌿🍁🍂🍃🍄🌾🌸🌰"));}
 @Test void noRecortaEspacios(){assertEquals(" un faro junto al mar ",PoliticaPassword.normalizar(" un faro junto al mar "));}
 @Test void sinSaltosNiSurrogadosInvalidos(){assertNotNull(PoliticaPassword.error("una frase suficientemente larga\n"));assertNotNull(PoliticaPassword.error("una frase suficientemente larga\uD800"));}
}
