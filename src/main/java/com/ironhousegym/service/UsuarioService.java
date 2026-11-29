
package com.ironhousegym.service;

import com.ironhousegym.entity.Rol;
import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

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

        String temporal = GeneradorContrasenaTemporal.generar();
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
        com.ironhousegym.validation.PoliticaPassword.validar(contrasenaTemporal);
        return registrarUsuarioCliente(datos, contrasenaTemporal);
    }

    private String registrarUsuarioCliente(RegistroUsuarioDTO datos, String contrasenaProporcionada) {

        String nombreCliente = com.ironhousegym.validation.DatosCliente.nombre(datos.getNombre());
        com.ironhousegym.validation.DatosCliente.dni(datos.getDocumento());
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

        if (usuarioRepository.existsByDocumento(documento) || usuarioRepository.findByDocumentoIgnoreCase(documento).isPresent()) {
            throw new IllegalArgumentException(
                    "Ya existe un cliente con ese DNI.");
        }

        if (usuarioRepository.existsByCorreo(correo) || usuarioRepository.findByCorreoIgnoreCase(correo).isPresent()) {
            throw new IllegalArgumentException(
                    "Ya existe un usuario con ese correo electrónico.");
        }

        Usuario usuario = new Usuario();
        usuario.setCodigo(generarCodigo());
        usuario.setNombre(nombreCliente);
        usuario.setDocumento(documento);
        usuario.setCorreo(correo);
        usuario.setRol(Rol.CLIENTE);
        usuario.setActivo(true);
        usuario.setDebeCambiarPassword(true);
        usuario.setIntentosFallidos(0);

        String temporal = (contrasenaProporcionada == null || contrasenaProporcionada.isBlank())
                ? GeneradorContrasenaTemporal.generar()
                : contrasenaProporcionada;
        usuario.setPassword(passwordEncoder.encode(temporal));

        usuarioRepository.save(usuario);

        return temporal;
    }

    private String generarCodigo() {
        String codigo;
        do {codigo=String.format(Locale.ROOT,"USR-%03d",usuarioRepository.siguienteNumeroCodigo());}
        while(usuarioRepository.existsByCodigo(codigo));
        return codigo;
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
        com.ironhousegym.validation.PoliticaPassword.validar(nueva);
        if(datos.getConfirmarPassword()==null || datos.getConfirmarPassword().isBlank())
            throw new IllegalArgumentException("Vuelve a escribir la nueva contraseña en el campo de confirmación.");

        if (!com.ironhousegym.validation.PoliticaPassword.normalizar(nueva).equals(
                com.ironhousegym.validation.PoliticaPassword.normalizar(datos.getConfirmarPassword()))) {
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
