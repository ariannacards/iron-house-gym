package com.ironhousegym.service;

import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RF01 vigente: actualiza los intentos dentro de una transacción con bloqueo de fila. */
@Service
public class IntentosAccesoService {
    public static final int MAX_INTENTOS = 3;
    public static final int MINUTOS_BLOQUEO = 5;
    private final UsuarioRepository usuarios;
    private final Clock reloj;

    public IntentosAccesoService(UsuarioRepository usuarios, Clock reloj) {
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Transactional
    public void registrarFallo(String correo) {
        buscar(correo).ifPresent(usuario -> {
            LocalDateTime ahora = LocalDateTime.now(reloj);
            if (!usuario.isActivo() || bloqueado(usuario, ahora)) return;
            if (usuario.getBloqueadoHasta() != null) usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
            usuario.setIntentosFallidos(usuario.getIntentosFallidos() + 1);
            if (usuario.getIntentosFallidos() >= MAX_INTENTOS) {
                usuario.setBloqueadoHasta(ahora.plusMinutes(MINUTOS_BLOQUEO));
            }
            usuarios.save(usuario);
        });
    }

    @Transactional
    public Optional<Usuario> registrarExito(String correo) {
        return buscar(correo).filter(usuario -> usuario.isActivo()
                && !bloqueado(usuario, LocalDateTime.now(reloj))).map(usuario -> {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
            return usuarios.save(usuario);
        });
    }

    private Optional<Usuario> buscar(String correo) {
        if (correo == null || correo.isBlank()) return Optional.empty();
        return usuarios.buscarParaAutenticacion(correo.trim().toLowerCase(Locale.ROOT));
    }

    private boolean bloqueado(Usuario usuario, LocalDateTime ahora) {
        return usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora);
    }
}
