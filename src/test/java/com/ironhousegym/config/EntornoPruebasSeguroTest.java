package com.ironhousegym.config;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;
class EntornoPruebasSeguroTest {
 GenericApplicationContext contexto(String perfil){
  var c=new GenericApplicationContext();var e=new MockEnvironment();e.setActiveProfiles(perfil);
  e.setProperty("spring.datasource.url","jdbc:postgresql://127.0.0.1:15439/ihg_test_fixture");e.setProperty("spring.datasource.username","ihg_test_fixture");
  e.setProperty("spring.jpa.hibernate.ddl-auto","validate");e.setProperty("spring.sql.init.mode","never");e.setProperty("server.address","127.0.0.1");c.setEnvironment(e);return c;
 }
 @Test void testAdmiteSoloDestinoDesechable(){try(var c=contexto("test")){assertDoesNotThrow(()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void rechazaBasesAnteriores(){try(var c=contexto("test")){((MockEnvironment)c.getEnvironment()).setProperty("spring.datasource.url","jdbc:postgresql://127.0.0.1:15439/irongym_aceptacion_20261123");assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void rechazaDdl(){try(var c=contexto("test")){((MockEnvironment)c.getEnvironment()).setProperty("spring.jpa.hibernate.ddl-auto","update");assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void rechazaJndi(){try(var c=contexto("test")){((MockEnvironment)c.getEnvironment()).setProperty("spring.datasource.jndi-name","no");assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void rechazaMezclarPerfiles(){try(var c=contexto("test")){((MockEnvironment)c.getEnvironment()).setActiveProfiles("test","produccion");assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void instalacionLocalUsaConfiguracionExterna(){try(var c=contexto("instalacion")){assertDoesNotThrow(()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void produccionExigeTlsYCookiesSeguras(){try(var c=contexto("produccion")){var e=(MockEnvironment)c.getEnvironment();assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));e.setProperty("spring.datasource.url","jdbc:postgresql://db.example.test:5432/ihg_instalacion?sslmode=verify-full");e.setProperty("server.address","0.0.0.0");e.setProperty("server.servlet.session.cookie.secure","true");assertDoesNotThrow(()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void produccionNoPermiteAdminBD(){try(var c=contexto("produccion")){((MockEnvironment)c.getEnvironment()).setProperty("spring.datasource.username","postgres");assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void herramientaRemotaExigeTls(){assertThrows(IllegalStateException.class,()->EntornoInstalacionSeguro.destino("jdbc:postgresql://db.example.test:5432/ihg_gym","ihg_app"));assertDoesNotThrow(()->EntornoInstalacionSeguro.destino("jdbc:postgresql://db.example.test:5432/ihg_gym?sslmode=verify-full","ihg_app"));}
 @Test void noSePuedeAnularTlsConParametrosDuplicados(){assertThrows(IllegalStateException.class,()->EntornoInstalacionSeguro.destino("jdbc:postgresql://db.example.test:5432/ihg_gym?sslmode=require&sslmode=disable","ihg_app"));assertThrows(IllegalStateException.class,()->EntornoInstalacionSeguro.destino("jdbc:postgresql://db.example.test:5432/ihg_gym?sslmode=require&%70assword=no-real","ihg_app"));} @Test void instalacionNoSeExponeSinHttps(){try(var c=contexto("instalacion")){((MockEnvironment)c.getEnvironment()).setProperty("server.address","0.0.0.0");assertThrows(IllegalStateException.class,()->new EntornoPruebasSeguro().initialize(c));}}
 @Test void urlMalformadaNoRevelaSuContenido(){var ex=assertThrows(IllegalStateException.class,()->EntornoInstalacionSeguro.destino("jdbc:postgresql://u:secreto-ficticio con espacio@db.example.test/ihg_gym","ihg_app"));assertEquals("URL JDBC no válida.",ex.getMessage());}
}
