package com.ironhousegym.config;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
@Configuration
public class CatalogoInicializador{
 @Bean @Order(0) CommandLineRunner sincronizarSecuenciaCatalogo(JdbcTemplate jdbc){
 return args->{
     jdbc.execute("SELECT setval('tipos_membresia_seq', GREATEST(COALESCE((SELECT MAX(id) FROM tipos_membresia),0)+1,(SELECT last_value FROM tipos_membresia_seq)),false)");
     // Los planes personalizados se identifican por el catálogo, no por el enum histórico.
     jdbc.execute("ALTER TABLE membresias ALTER COLUMN tipo_membresia DROP NOT NULL");
 };
 }
}
