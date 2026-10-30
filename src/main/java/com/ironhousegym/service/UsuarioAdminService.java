package com.ironhousegym.service;

import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class UsuarioAdminService {
    private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public UsuarioAdminService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void actualizarDatos(Long id, String nombre, String correo) {
        if (nombre == null || nombre.isBlank() || nombre.trim().length()>100) {
            throw new IllegalArgumentException("Ingresa un nombre completo de hasta 100 caracteres.");
        }
        com.ironhousegym.validation.ValidadorCorreo.validar(correo);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));
        String correoNormalizado = correo.trim().toLowerCase(Locale.ROOT);
        usuarioRepository.findByCorreo(correoNormalizado).ifPresent(existente -> {
            if (!existente.getId().equals(usuario.getId())) {
                throw new IllegalArgumentException("Ya existe otro usuario con ese correo electrónico.");
            }
        });
        usuario.setNombre(nombre.trim());
        usuario.setCorreo(correoNormalizado);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo, String correoActual) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));

        if (usuario.getRol() == Rol.ADMINISTRADOR) {
            throw new IllegalArgumentException("Por seguridad, no se puede desactivar una cuenta administradora desde este módulo.");
        }
        if (correoActual != null && usuario.getCorreo().equalsIgnoreCase(correoActual)) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
        }
        usuario.setActivo(activo);
        if (activo) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
        }
        usuarioRepository.save(usuario);
    }

    @Transactional
    public String restablecerContrasenaTemporal(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));
        if (!usuario.isActivo()) {
            throw new IllegalArgumentException("Activa la cuenta antes de restablecer su contraseña.");
        }

        String temporal = generarContrasenaTemporal();
        usuario.setPassword(passwordEncoder.encode(temporal));
        usuario.setDebeCambiarPassword(true);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);
        return temporal;
    }

    private String generarContrasenaTemporal() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 14; i++) {
            password.append(CARACTERES.charAt(random.nextInt(CARACTERES.length())));
        }
        return password.toString();
    }
}
