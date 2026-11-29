package com.ironhousegym.config;
import org.springframework.context.annotation.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import javax.sql.DataSource;
@Configuration @Profile({"instalacion","produccion"})
public class VerificacionConexionInstalada {
 @Bean ApplicationRunner verificarIdentidad(DataSource ds,Environment env){return args->{
  String base=EntornoInstalacionSeguro.destino(env.getProperty("spring.datasource.url"),env.getProperty("spring.datasource.username"));
  try(var c=ds.getConnection()){
   c.setReadOnly(true);
   try(var s=c.createStatement();var r=s.executeQuery("select current_database(),current_user,rolsuper,rolcreatedb,rolcreaterole from pg_roles where rolname=current_user")){
    if(!r.next()||!base.equals(r.getString(1))||!env.getProperty("spring.datasource.username").equals(r.getString(2))||r.getBoolean(3)||r.getBoolean(4)||r.getBoolean(5))throw new IllegalStateException("Destino o privilegios incorrectos");
   }
  }
 }; }
}
