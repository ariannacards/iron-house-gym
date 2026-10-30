
package com.ironhousegym.service;

import com.ironhousegym.entity.Rol;
import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class UsuarioService {

    private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public String registrarUsuario(RegistroUsuarioDTO datos) {

        com.ironhousegym.validation.ValidadorCorreo.validar(datos.getCorreo());
        String correo = datos.getCorreo().trim()
                .toLowerCase(Locale.ROOT);

        if (datos.getRol() != Rol.RECEPCION
                && datos.getRol() != Rol.ENTRENADOR) {
            throw new IllegalArgumentException(
                    "Solo se permite registrar usuarios de Recepción o Entrenador.");
        }
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new IllegalArgumentException(
                    "Ya existe un usuario con ese correo electrónico.");
        }

        Usuario usuario = new Usuario();
        usuario.setCodigo(generarCodigo());
        usuario.setNombre(datos.getNombre().trim());
        usuario.setCorreo(correo);
        usuario.setRol(datos.getRol());
        usuario.setActivo(true);
        usuario.setDebeCambiarPassword(true);
        usuario.setIntentosFallidos(0);

        String temporal = generarContrasenaTemporal();
        usuario.setPassword(passwordEncoder.encode(temporal));

        usuarioRepository.save(usuario);

        return temporal;
    }

    @Transactional
    public String registrarCliente(RegistroUsuarioDTO datos) {
        if (datos.getRol() != Rol.CLIENTE) {
            throw new IllegalArgumentException(
                    "Este registro solo permite crear clientes.");
        }
        return registrarUsuarioCliente(datos, null);
    }

    /** Registra un cliente usando la contraseña temporal confirmada en el asistente de recepción. */
    @Transactional
    public String registrarCliente(RegistroUsuarioDTO datos, String contrasenaTemporal) {
        if (datos.getRol() != Rol.CLIENTE) {
            throw new IllegalArgumentException(
                    "Este registro solo permite crear clientes.");
        }
        if (contrasenaTemporal == null || contrasenaTemporal.isBlank()
                || contrasenaTemporal.length() < 12 || contrasenaTemporal.length() > 64) {
            throw new IllegalArgumentException(
                    "La contraseña temporal debe tener entre 12 y 64 caracteres.");
        }
        return registrarUsuarioCliente(datos, contrasenaTemporal.trim());
    }

    private String registrarUsuarioCliente(RegistroUsuarioDTO datos, String contrasenaProporcionada) {

        com.ironhousegym.validation.ValidadorCorreo.validar(datos.getCorreo());
        String correo = datos.getCorreo().trim()
                .toLowerCase(Locale.ROOT);

        if (datos.getDocumento() == null
                || datos.getDocumento().isBlank()) {
            throw new IllegalArgumentException(
                    "Ingresa el documento del cliente.");
        }

        String documento = datos.getDocumento().trim()
                .toUpperCase(Locale.ROOT);

        if (usuarioRepository.existsByDocumento(documento)) {
            throw new IllegalArgumentException(
                    "Ya existe un cliente con ese documento.");
        }

        if (usuarioRepository.existsByCorreo(correo)) {
            throw new IllegalArgumentException(
                    "Ya existe un usuario con ese correo electrónico.");
        }

        Usuario usuario = new Usuario();
        usuario.setCodigo(generarCodigo());
        usuario.setNombre(datos.getNombre().trim());
        usuario.setDocumento(documento);
        usuario.setCorreo(correo);
        usuario.setRol(Rol.CLIENTE);
        usuario.setActivo(true);
        usuario.setDebeCambiarPassword(true);
        usuario.setIntentosFallidos(0);

        String temporal = (contrasenaProporcionada == null || contrasenaProporcionada.isBlank())
                ? generarContrasenaTemporal()
                : contrasenaProporcionada;
        usuario.setPassword(passwordEncoder.encode(temporal));

        usuarioRepository.save(usuario);

        return temporal;
    }

    private String generarCodigo() {
        long numero = 1;

        while (true) {
            String codigo = String.format("USR-%03d", numero);

            if (!usuarioRepository.existsByCodigo(codigo)) {
                return codigo;
            }

            numero++;
        }
    }

    private String generarContrasenaTemporal() {
        StringBuilder password = new StringBuilder();

        for (int i = 0; i < 14; i++) {
            password.append(
                    CARACTERES.charAt(random.nextInt(CARACTERES.length())));
        }

        return password.toString();
    }

    @Transactional
    public void cambiarPassword(
            String correo,
            com.ironhousegym.dto.CambiarPasswordDTO datos) {

        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));

        if (!passwordEncoder.matches(
                datos.getPasswordActual(), usuario.getPassword())) {
            throw new IllegalArgumentException(
                    "La contraseña actual es incorrecta.");
        }

        String nueva = datos.getPasswordNueva();
        if(nueva==null || nueva.isBlank())throw new IllegalArgumentException("Ingresa la nueva contraseña.");
        if(nueva.length()<8)throw new IllegalArgumentException("La nueva contraseña debe tener al menos 8 caracteres.");
        if(nueva.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("La nueva contraseña es demasiado larga. Reduce su longitud, especialmente si usas emojis.");
        if(datos.getConfirmarPassword()==null || datos.getConfirmarPassword().isBlank())
            throw new IllegalArgumentException("Vuelve a escribir la nueva contraseña en el campo de confirmación.");

        if (!nueva.equals(datos.getConfirmarPassword())) {
            throw new IllegalArgumentException(
                    "Las contraseñas nuevas no coinciden.");
        }

        if (passwordEncoder.matches(nueva, usuario.getPassword())) {
            throw new IllegalArgumentException(
                    "La nueva contraseña debe ser diferente de la actual.");
        }

        usuario.setPassword(passwordEncoder.encode(nueva));
        usuario.setDebeCambiarPassword(false);
        usuario.setIntentosFallidos(0);

        usuarioRepository.save(usuario);
    }

}
