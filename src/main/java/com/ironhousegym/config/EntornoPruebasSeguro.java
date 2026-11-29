package com.ironhousegym.config;
import org.springframework.context.*;
import org.springframework.core.Ordered;
import java.util.*;
public final class EntornoPruebasSeguro implements ApplicationContextInitializer<ConfigurableApplicationContext>, Ordered {
 public int getOrder(){return Ordered.HIGHEST_PRECEDENCE;}
 public void initialize(ConfigurableApplicationContext c){
  var e=c.getEnvironment();String[] activos=e.getActiveProfiles();var perfiles=Set.of(activos.length==0?e.getDefaultProfiles():activos);
  if(perfiles.equals(Set.of("test"))){
   String u=e.getProperty("spring.datasource.url",""),r=e.getProperty("spring.datasource.username","");
   if(!u.matches("jdbc:postgresql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/ihg_test_[a-z0-9_]+")||!r.matches("ihg_test_[a-z0-9_]+")
    ||!"validate".equals(e.getProperty("spring.jpa.hibernate.ddl-auto"))||!"never".equals(e.getProperty("spring.sql.init.mode"))||e.containsProperty("spring.datasource.jndi-name"))
    throw new IllegalStateException("TEST_DESTINO_NO_AUTORIZADO");
   return;
  }
  if(perfiles.size()!=1||(!perfiles.contains("instalacion")&&!perfiles.contains("produccion")))throw new IllegalStateException("PERFILES_NO_AUTORIZADOS");
  EntornoInstalacionSeguro.validar(e,perfiles.iterator().next());
 }
}
