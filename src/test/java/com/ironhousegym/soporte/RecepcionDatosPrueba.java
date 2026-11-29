package com.ironhousegym.soporte;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import org.springframework.security.crypto.password.PasswordEncoder;
public record RecepcionDatosPrueba(Usuario admin,Usuario recepcion,Usuario entrenador,Usuario nuevoEntrenador,Usuario cliente,Usuario otroCliente,TipoMembresiaCatalogo tipo,Membresia vigente,Membresia anterior){
 public static final String CLAVE="RecepcionSoloPrueba2026!";
 public static RecepcionDatosPrueba crear(UsuarioRepository usuarios,MembresiaRepository membresias,TipoMembresiaCatalogoRepository tipos,PasswordEncoder encoder){
  var hash=encoder.encode(CLAVE);var admin=usuario(usuarios,Rol.ADMINISTRADOR,"Administrador Prueba",hash);var r=usuario(usuarios,Rol.RECEPCION,"Recepcion Prueba",hash);
  var e=usuario(usuarios,Rol.ENTRENADOR,"Entrenador Anterior",hash);var n=usuario(usuarios,Rol.ENTRENADOR,"Entrenador Nuevo",hash);
  var c=usuario(usuarios,Rol.CLIENTE,"Cliente Actual",hash);var otro=usuario(usuarios,Rol.CLIENTE,"Otro Cliente",hash);
  var t=new TipoMembresiaCatalogo();t.setNombre("Plan ET4 "+UUID.randomUUID());t.setDuracionDias(30);t.setPrecio(new BigDecimal("100"));t.setActivo(true);tipos.saveAndFlush(t);
  var vigente=crearMembresia(membresias,c,e,t,LocalDate.now(),LocalDate.now().plusDays(29),EstadoMembresia.VIGENTE);
  var anterior=crearMembresia(membresias,c,e,t,LocalDate.now().minusDays(100),LocalDate.now().minusDays(71),EstadoMembresia.VENCIDA);
  return new RecepcionDatosPrueba(admin,r,e,n,c,otro,t,vigente,anterior);
 }
 static Usuario usuario(UsuarioRepository repo,Rol rol,String nombre,String hash){String id=UUID.randomUUID().toString().substring(0,12);var u=new Usuario();u.setCodigo("ET4-"+id);u.setNombre(nombre+" "+id.chars().filter(c->c!='-').mapToObj(c->String.valueOf(Character.isDigit(c)?(char)('k'+c-'0'):(char)c)).collect(java.util.stream.Collectors.joining()));u.setCorreo(id+"@ejemplo.test");u.setRol(rol);u.setPassword(hash);u.setActivo(true);u.setDebeCambiarPassword(false);if(rol==Rol.CLIENTE)u.setDocumento("DOC-"+id.toUpperCase(Locale.ROOT));return repo.saveAndFlush(u);}
 public static Membresia crearMembresia(MembresiaRepository repo,Usuario c,Usuario e,TipoMembresiaCatalogo t,LocalDate inicio,LocalDate fin,EstadoMembresia estado){var m=new Membresia();m.setCodigo("ET4-"+UUID.randomUUID().toString().substring(0,12));m.setCliente(c);m.setEntrenador(e);m.setTipoCatalogo(t);m.setFechaInicio(inicio);m.setFechaRegistro(LocalDate.now());m.setFechaVencimiento(fin);m.setEstado(estado);return repo.saveAndFlush(m);}
 public List<Usuario> actores(){return List.of(admin,recepcion,entrenador,nuevoEntrenador,cliente,otroCliente);}
}
