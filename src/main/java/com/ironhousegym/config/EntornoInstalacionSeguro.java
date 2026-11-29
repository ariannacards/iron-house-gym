package com.ironhousegym.config;
import org.springframework.core.env.Environment;
import java.net.URI;
import java.util.*;
public final class EntornoInstalacionSeguro {
 private EntornoInstalacionSeguro(){}
 public static String destino(String url,String rol){
  if(url==null||!url.startsWith("jdbc:postgresql://")||rol==null||!rol.matches("[a-z][a-z0-9_]{0,62}")||Set.of("postgres","root").contains(rol))throw new IllegalStateException("Conexión o rol no autorizados.");
  URI uri;try{uri=URI.create(url.substring(5));}catch(IllegalArgumentException ex){throw new IllegalStateException("URL JDBC no válida.");}String base=uri.getPath()==null?"":uri.getPath().replaceFirst("^/","");
  if(uri.getHost()==null||uri.getUserInfo()!=null||!base.matches("[a-z][a-z0-9_]{0,62}")||Set.of("postgres","template0","template1").contains(base)||base.contains("irongym")||base.contains("aceptacion")||base.contains("etapa1")||(uri.getQuery()!=null&&uri.getQuery().toLowerCase(Locale.ROOT).matches(".*(?:password|user)=.*")))throw new IllegalStateException("Usa una base nueva y credenciales externas, sin destinos de laboratorio protegidos.");
  if(!Set.of("127.0.0.1","localhost").contains(uri.getHost())&&!tls(uri))throw new IllegalStateException("Una conexión remota requiere PostgreSQL cifrado.");
  parametros(uri);
  return base;
 }
 private static Map<String,String> parametros(URI uri){
  Map<String,String> p=new HashMap<>();
  for(String parte:Objects.toString(uri.getRawQuery(),"").split("&")){
   if(parte.isEmpty())continue;
   String[] par=parte.split("=",2);String clave=java.net.URLDecoder.decode(par[0],java.nio.charset.StandardCharsets.UTF_8);String valor=par.length==2?java.net.URLDecoder.decode(par[1],java.nio.charset.StandardCharsets.UTF_8):"";
   if(p.putIfAbsent(clave,valor)!=null||Set.of("password","user","sslpassword").contains(clave.toLowerCase(Locale.ROOT)))throw new IllegalStateException("Parámetros JDBC duplicados o credenciales dentro de URL no autorizados.");
  }
  return p;
 }
 private static boolean tls(URI uri){return Set.of("require","verify-ca","verify-full").contains(parametros(uri).getOrDefault("sslmode",""));}
 public static void validar(Environment e,String perfil){
  if("instalacion".equals(perfil)&&!"127.0.0.1".equals(e.getProperty("server.address")))throw new IllegalStateException("La instalación local solo escucha en loopback.");
  String url=e.getProperty("spring.datasource.url");destino(url,e.getProperty("spring.datasource.username"));
  if(!"validate".equals(e.getProperty("spring.jpa.hibernate.ddl-auto"))||!"never".equals(e.getProperty("spring.sql.init.mode"))||e.containsProperty("spring.datasource.jndi-name"))throw new IllegalStateException("Se exige validate y sin inicializaciones automáticas.");
  URI uri;try{uri=URI.create(url.substring(5));}catch(IllegalArgumentException ex){throw new IllegalStateException("URL JDBC no válida.");}
  if(perfil.equals("instalacion")){
   if(!Set.of("127.0.0.1","localhost").contains(uri.getHost())||!"127.0.0.1".equals(e.getProperty("server.address")))throw new IllegalStateException("La instalación local solo admite loopback.");
  } else if(perfil.equals("produccion")){
   String query=Objects.toString(uri.getQuery(),"");
   if(!tls(uri)||!"true".equals(e.getProperty("server.servlet.session.cookie.secure"))||!"0.0.0.0".equals(e.getProperty("server.address")))throw new IllegalStateException("Producción exige TLS PostgreSQL y cookies seguras.");
  }else throw new IllegalStateException("Perfil no autorizado.");
 }
}
