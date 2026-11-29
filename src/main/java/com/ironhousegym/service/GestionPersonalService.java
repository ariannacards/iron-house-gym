package com.ironhousegym.service;

import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Unidad de trabajo de personal: el cambio y su auditoría confirman o revierten juntos. */
@Service
@Transactional
public class GestionPersonalService {
    private final UsuarioRepository usuarios;
    private final UsuarioService registro;
    private final UsuarioAdminService administracion;
    private final MovimientoService movimientos;

    public GestionPersonalService(UsuarioRepository usuarios, UsuarioService registro,
                                  UsuarioAdminService administracion, MovimientoService movimientos) {
        this.usuarios = usuarios;
        this.registro = registro;
        this.administracion = administracion;
        this.movimientos = movimientos;
    }

    private void administrador(String correo) {
        usuarios.findByCorreo(correo)
                .filter(u -> u.isActivo() && u.getRol() == Rol.ADMINISTRADOR)
                .orElseThrow(() -> new AccessDeniedException("Solo un Administrador activo puede gestionar personal."));
    }

    public String registrar(RegistroUsuarioDTO datos, String actor) {
        administrador(actor);
        String temporal = registro.registrarUsuario(datos);
        var cuenta = usuarios.findByCorreo(datos.getCorreo().trim().toLowerCase(java.util.Locale.ROOT)).orElseThrow();
        movimientos.registrarComo(actor, "USUARIO_CREADO", "Usuario #" + cuenta.getId() + "; cuenta de " + datos.getRol());
        return temporal;
    }

    public void actualizar(Long id, String nombre, String correo, String actor) {
        administrador(actor);
        administracion.actualizarDatos(id, nombre, correo);
        movimientos.registrarComo(actor, "USUARIO_EDITADO", "Usuario #" + id);
    }

    public void cambiarEstado(Long id, boolean activo, String actor) {
        administrador(actor);
        administracion.cambiarEstado(id, activo, actor);
        movimientos.registrarComo(actor, activo ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO", "Usuario #" + id);
    }

    public String restablecer(Long id, String actor) {
        administrador(actor);
        String temporal = administracion.restablecerContrasenaTemporal(id);
        movimientos.registrarComo(actor, "ACCESO_RESTABLECIDO", "Usuario #" + id);
        return temporal;
    }
}
