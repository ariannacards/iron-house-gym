package com.ironhousegym.dao.jpa;

import com.ironhousegym.dao.UsuarioDAO;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Adaptador del puerto de usuarios hacia Spring Data JPA. */
@Repository
public class UsuarioJpaDAO implements UsuarioDAO {
    private final UsuarioRepository repository;

    public UsuarioJpaDAO(UsuarioRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Usuario> findByCorreo(String correo) {
        return repository.findByCorreo(correo);
    }

    @Override
    public Usuario save(Usuario usuario) {
        return repository.save(usuario);
    }
}
