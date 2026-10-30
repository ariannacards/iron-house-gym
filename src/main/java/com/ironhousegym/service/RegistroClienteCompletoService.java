package com.ironhousegym.service;

import com.ironhousegym.dto.RegistroClienteWizardDTO;
import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RegistroClienteCompletoService {

    private final UsuarioService usuarioService;
    private final MembresiaService membresiaService;
    private final UsuarioRepository usuarioRepository;

    public RegistroClienteCompletoService(
            UsuarioService usuarioService,
            MembresiaService membresiaService,
            UsuarioRepository usuarioRepository) {
        this.usuarioService = usuarioService;
        this.membresiaService = membresiaService;
        this.usuarioRepository = usuarioRepository;
    }

    /** Guarda la cuenta del cliente y su primera membresía en una sola transacción. */
    @Transactional
    public RegistroClienteCompletoResultado registrar(RegistroClienteWizardDTO datos) {
        RegistroUsuarioDTO usuarioDatos = new RegistroUsuarioDTO();
        usuarioDatos.setNombre(datos.getNombre());
        usuarioDatos.setDocumento(datos.getDocumento());
        usuarioDatos.setCorreo(datos.getCorreo());
        usuarioDatos.setRol(Rol.CLIENTE);

        String contrasenaTemporal = usuarioService.registrarCliente(
                usuarioDatos, datos.getContrasenaTemporal());

        String correoNormalizado = datos.getCorreo().trim().toLowerCase(Locale.ROOT);
        Usuario cliente = usuarioRepository.findByCorreo(correoNormalizado)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se pudo recuperar el cliente recién registrado."));

        Membresia membresia = datos.getTipoCatalogoId()!=null
            ? membresiaService.registrarDesdeCatalogo(cliente.getId(),datos.getEntrenadorId(),datos.getTipoCatalogoId(),datos.getFechaInicio())
            : membresiaService.registrarMembresia(
                cliente.getId(),
                datos.getEntrenadorId(),
                datos.getTipo(),
                datos.getFechaInicio());

        return new RegistroClienteCompletoResultado(
                cliente.getCodigo(),
                cliente.getNombre(),
                cliente.getCorreo(),
                membresia.getCodigo(),
                membresia.getTipoCatalogo()!=null ? membresia.getTipoCatalogo().getNombre() : membresia.getTipo().getEtiqueta(),
                membresia.getFechaVencimiento(),
                contrasenaTemporal);
    }
}
