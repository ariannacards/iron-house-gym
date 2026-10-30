
package com.ironhousegym.service;

import com.ironhousegym.entity.Usuario;
import com.ironhousegym.dao.UsuarioDAO;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioDAO usuarioDAO;

    public UsuarioDetailsService(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    @Override
    public UserDetails loadUserByUsername(String correo)
            throws UsernameNotFoundException {

        String correoNormalizado = correo.trim().toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioDAO
                .findByCorreo(correoNormalizado)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Credenciales inválidas"));

        if (usuario.getBloqueadoHasta() != null
                && !usuario.getBloqueadoHasta()
                        .isAfter(java.time.LocalDateTime.now())) {

            usuario.setBloqueadoHasta(null);
            usuario.setIntentosFallidos(0);
            usuarioDAO.save(usuario);
        }

        boolean bloqueado = usuario.getBloqueadoHasta() != null
                && usuario.getBloqueadoHasta().isAfter(LocalDateTime.now());

        return User.withUsername(usuario.getCorreo())
                .password(usuario.getPassword())
                .roles(usuario.getRol().name())
                .disabled(!usuario.isActivo())
                .accountLocked(bloqueado)
                .build();
    }
}
