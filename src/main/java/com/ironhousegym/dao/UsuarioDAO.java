package com.ironhousegym.dao;

import com.ironhousegym.entity.Usuario;
import java.util.Optional;

/** Puerto de persistencia requerido por el servicio de acceso. */
public interface UsuarioDAO {
    Optional<Usuario> findByCorreo(String correo);

    Usuario save(Usuario usuario);
}
