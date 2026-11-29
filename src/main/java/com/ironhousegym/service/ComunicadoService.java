package com.ironhousegym.service;

import com.ironhousegym.dto.ComunicadoForm;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.ComunicadoRepository;
import com.ironhousegym.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ComunicadoService {
    private final ComunicadoRepository comunicados;
    private final UsuarioRepository usuarios;
    private final MovimientoService movimientos;
    public ComunicadoService(ComunicadoRepository comunicados, UsuarioRepository usuarios,
            MovimientoService movimientos) {
        this.comunicados = comunicados; this.usuarios = usuarios; this.movimientos = movimientos;
    }
    private Usuario actor(String correo) {
        return usuarios.findByCorreo(correo).filter(Usuario::isActivo)
                .orElseThrow(() -> new AccessDeniedException("No tienes acceso a los comunicados."));
    }
    private Usuario administrador(String correo) {
        var actor = actor(correo);
        if (actor.getRol() != Rol.ADMINISTRADOR) throw new AccessDeniedException("Solo el Administrador puede gestionar comunicados.");
        return actor;
    }
    public boolean esAdministrador(String correo) { return actor(correo).getRol() == Rol.ADMINISTRADOR; }
    public Page<Comunicado> listar(String correo, int pagina, int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 100) throw new IllegalArgumentException("Indica una página y un tamaño entre 1 y 100.");
        var page = PageRequest.of(pagina, tamano);
        return esAdministrador(correo) ? comunicados.findAllByOrderByFechaPublicacionDescIdDesc(page)
                : comunicados.findByEstadoOrderByFechaPublicacionDescIdDesc(EstadoComunicado.PUBLICADO, page);
    }
    public Comunicado consultar(Long id, String correo) {
        var actor = actor(correo);
        return comunicados.findById(id)
                .filter(c -> c.getEstado() == EstadoComunicado.PUBLICADO || actor.getRol() == Rol.ADMINISTRADOR)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El comunicado ya no está disponible."));
    }
    public ComunicadoForm formulario(Long id, String correo) {
        administrador(correo); var c = consultar(id, correo); var f = new ComunicadoForm();
        f.setTitulo(c.getTitulo()); f.setContenido(c.getContenido()); f.setFechaReferencia(c.getFechaReferencia()); return f;
    }
    private void contenido(Comunicado c, ComunicadoForm f) {
        if (f.getTitulo() == null || f.getTitulo().isBlank() || f.getTitulo().length() > 120)
            throw new IllegalArgumentException("Ingresa un título de hasta 120 caracteres.");
        if (f.getContenido() == null || f.getContenido().isBlank() || f.getContenido().length() > 5000)
            throw new IllegalArgumentException("Ingresa el contenido, hasta 5000 caracteres.");
        c.setTitulo(f.getTitulo().trim()); c.setContenido(f.getContenido().trim());
        c.setFechaReferencia(f.getFechaReferencia()); c.setActualizadoEn(LocalDateTime.now(ZoneId.of("America/Lima")));
    }
    @Transactional
    public Comunicado publicar(ComunicadoForm f, String correo) {
        var actor = administrador(correo); var c = new Comunicado(); contenido(c, f);
        c.setAutor(actor); c.setFechaPublicacion(c.getActualizadoEn()); c.setEstado(EstadoComunicado.PUBLICADO);
        comunicados.saveAndFlush(c);
        movimientos.registrarComo(correo, "COMUNICADO_PUBLICADO", "Comunicado #" + c.getId()); return c;
    }
    @Transactional
    public void actualizar(Long id, ComunicadoForm f, String correo) {
        administrador(correo); var c = consultar(id, correo); contenido(c, f); comunicados.saveAndFlush(c);
        movimientos.registrarComo(correo, "COMUNICADO_ACTUALIZADO", "Comunicado #" + id);
    }
    @Transactional
    public void retirar(Long id, String correo) {
        administrador(correo); var c = consultar(id, correo);
        if (c.getEstado() == EstadoComunicado.RETIRADO) throw new IllegalArgumentException("El comunicado ya está retirado.");
        c.setEstado(EstadoComunicado.RETIRADO); c.setRetiradoEn(LocalDateTime.now(ZoneId.of("America/Lima")));
        c.setActualizadoEn(c.getRetiradoEn()); comunicados.saveAndFlush(c);
        movimientos.registrarComo(correo, "COMUNICADO_RETIRADO", "Comunicado #" + id);
    }
}
