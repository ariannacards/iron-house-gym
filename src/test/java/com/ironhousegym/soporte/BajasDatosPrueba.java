package com.ironhousegym.soporte;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Datos sintéticos exclusivos del perfil test; cada instancia usa códigos únicos. */
public record BajasDatosPrueba(Usuario administrador, Usuario recepcion, Usuario entrenador,
        Usuario cliente, Usuario otroCliente, Membresia membresia, Membresia otraMembresia) {
    public static final String CLAVE = "BajasSoloPrueba2026!";
    public static BajasDatosPrueba crear(UsuarioRepository usuarios, MembresiaRepository membresias,
            TipoMembresiaCatalogoRepository tipos, PasswordEncoder encoder) {
        var hash=encoder.encode(CLAVE);
        var admin=usuario(usuarios,Rol.ADMINISTRADOR,hash);var recepcion=usuario(usuarios,Rol.RECEPCION,hash);
        var entrenador=usuario(usuarios,Rol.ENTRENADOR,hash);var cliente=usuario(usuarios,Rol.CLIENTE,hash);
        var otro=usuario(usuarios,Rol.CLIENTE,hash);
        var tipo=new TipoMembresiaCatalogo();tipo.setNombre("ET3 Plan "+UUID.randomUUID());tipo.setDuracionDias(30);
        tipo.setPrecio(new BigDecimal("100.00"));tipo.setActivo(true);tipos.saveAndFlush(tipo);
        var m=membresia(membresias,cliente,entrenador,tipo);var otra=membresia(membresias,cliente,entrenador,tipo);
        return new BajasDatosPrueba(admin,recepcion,entrenador,cliente,otro,m,otra);
    }
    static Usuario usuario(UsuarioRepository repo,Rol rol,String hash) {
        String id=UUID.randomUUID().toString().substring(0,12);var u=new Usuario();u.setCodigo("ET3-"+id);
        u.setNombre("Prueba ET3 "+rol);u.setCorreo(id+"@ejemplo.test");u.setRol(rol);u.setActivo(true);
        u.setDebeCambiarPassword(false);u.setPassword(hash);return repo.saveAndFlush(u);
    }
    static Membresia membresia(MembresiaRepository repo,Usuario cliente,Usuario entrenador,TipoMembresiaCatalogo tipo) {
        var m=new Membresia();m.setCodigo("ET3-"+UUID.randomUUID().toString().substring(0,12));m.setCliente(cliente);m.setEntrenador(entrenador);
        m.setTipoCatalogo(tipo);m.setTipo(TipoMembresia.MENSUAL);m.setFechaInicio(LocalDate.now());m.setFechaRegistro(LocalDate.now());
        m.setFechaVencimiento(LocalDate.now().plusDays(30));m.setEstado(EstadoMembresia.VIGENTE);return repo.saveAndFlush(m);
    }
    public List<Usuario> actores(){return List.of(administrador,recepcion,entrenador,cliente,otroCliente);}
}
