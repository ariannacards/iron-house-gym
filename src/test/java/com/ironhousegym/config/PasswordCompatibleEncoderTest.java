package com.ironhousegym.config;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
class PasswordCompatibleEncoderTest {
 final PasswordCompatibleEncoder encoder=new PasswordCompatibleEncoder();
 @Test void loginHeredadoNoAplicaPoliticaNiModificaHash(){String antiguo=new BCryptPasswordEncoder().encode("vieja");assertTrue(encoder.matches("vieja",antiguo));assertFalse(encoder.upgradeEncoding(antiguo));}
 @Test void nuevasConNfcNoCambianSemanticaDeLasAntiguas(){String nueva=encoder.encode("nubes de otoño!");assertTrue(nueva.startsWith("{bcrypt-nfc}$2a$12$"));assertTrue(encoder.matches("nubes de oton\u0303o!",nueva));String anterior=new BCryptPasswordEncoder().encode("nubes de oton\u0303o!");assertFalse(encoder.matches("nubes de otoño!",anterior));}
 @Test void nuevoHashConservaEspacios(){String h=encoder.encode(" un faro junto al mar ");assertTrue(encoder.matches(" un faro junto al mar ",h));assertFalse(encoder.matches("un faro junto al mar",h));}
 @Test void rechazaMasDe72Bytes(){assertThrows(IllegalArgumentException.class,()->encoder.encode("x".repeat(73)));assertFalse(encoder.matches("x".repeat(73),encoder.encode("x".repeat(72))));}
 @Test void salAleatoriaNoReutilizaHash(){assertNotEquals(encoder.encode("nubes de otoño!"),encoder.encode("nubes de otoño!"));}
}
