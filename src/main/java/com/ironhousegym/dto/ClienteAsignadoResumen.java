package com.ironhousegym.dto;
import com.ironhousegym.entity.Usuario;
/** Información mínima de asignación; no contiene documento, correo ni contraseña. */
public record ClienteAsignadoResumen(Long id,String codigo,String nombre,boolean activo){
 public static ClienteAsignadoResumen de(Usuario u){return new ClienteAsignadoResumen(u.getId(),u.getCodigo(),u.getNombre(),u.isActivo());}
}
