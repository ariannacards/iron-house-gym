package com.ironhousegym.service;

import com.ironhousegym.entity.EstadoMembresia;
import com.ironhousegym.entity.EstadoSolicitudBaja;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.SolicitudBaja;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.MembresiaRepository;
import com.ironhousegym.repository.SolicitudBajaRepository;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class SolicitudBajaService {

    private final SolicitudBajaRepository solicitudRepository;
    private final MembresiaRepository membresiaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoService movimientos;

    public SolicitudBajaService(
            SolicitudBajaRepository solicitudRepository,
            MembresiaRepository membresiaRepository,
            UsuarioRepository usuarioRepository, MovimientoService movimientos) {
        this.solicitudRepository = solicitudRepository;
        this.membresiaRepository = membresiaRepository;
        this.usuarioRepository = usuarioRepository;
        this.movimientos = movimientos;
    }

    @Transactional(readOnly = true)
    public List<SolicitudBaja> listarSolicitudes() {
        return solicitudRepository.findAllByOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public List<com.ironhousegym.dto.SolicitudBajaHistorica> listarHistoricas() {
        return solicitudRepository.consultarHistoricas();
    }

    @Transactional(readOnly = true)
    public SolicitudBaja obtenerSolicitud(Long id) {
        return solicitudRepository.buscarConDetallesPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la solicitud indicada."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarClientesActivos() {
        return usuarioRepository.findAll().stream()
                .filter(u -> u.getRol() == Rol.CLIENTE && u.isActivo())
                .sorted((a, b) -> a.getNombre().compareToIgnoreCase(b.getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Membresia> listarMembresiasVigentes() {
        LocalDate hoy = LocalDate.now();
        return membresiaRepository.findAllByOrderByIdDesc().stream()
                .filter(m -> m.getEstado() == EstadoMembresia.VIGENTE)
                .filter(m -> m.getFechaVencimiento() != null && !m.getFechaVencimiento().isBefore(hoy))
                .filter(m -> m.getCliente() != null
                        && m.getCliente().getRol() == Rol.CLIENTE
                        && m.getCliente().isActivo())
                .toList();
    }

    @Transactional(readOnly=true)
    public List<Membresia> vigentesDelCliente(Long id) {
        if(id==null)return List.of();
        var hoy=com.ironhousegym.domain.FechaInicioMembresia.hoy();
        return membresiaRepository.findByCliente_IdOrderByIdDesc(id).stream()
                .filter(m->m.getEstado()==EstadoMembresia.VIGENTE&&m.getFechaVencimiento()!=null&&!m.getFechaVencimiento().isBefore(hoy))
                .filter(m->m.getCliente()!=null&&m.getCliente().getRol()==Rol.CLIENTE&&m.getCliente().isActivo()).toList();
    }

    @Transactional
    public SolicitudBaja registrarSolicitud(
            Long clienteId, Long membresiaId, String motivo, String correoRecepcion) {

        if (clienteId == null) {
            throw new IllegalArgumentException("Selecciona el cliente.");
        }
        if (membresiaId == null) {
            throw new IllegalArgumentException("Selecciona la membresía que deseas dar de baja.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Describe el motivo de la solicitud.");
        }
        String motivoLimpio = motivo.trim();
        if (motivoLimpio.length() > 500) {
            throw new IllegalArgumentException("El motivo no puede superar los 500 caracteres.");
        }

        Usuario recepcion = actorAutorizado(correoRecepcion, Rol.RECEPCION);

        Usuario cliente = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el cliente seleccionado."));
        if (cliente.getRol() != Rol.CLIENTE || !cliente.isActivo()) {
            throw new IllegalArgumentException("El usuario seleccionado no es un cliente activo.");
        }

        Membresia membresia = membresiaRepository.bloquearParaBaja(membresiaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la membresía seleccionada."));
        if (membresia.getCliente() == null || !clienteId.equals(membresia.getCliente().getId())) {
            throw new IllegalArgumentException("La membresía no pertenece al cliente seleccionado.");
        }
        if (membresia.getEstado() != EstadoMembresia.VIGENTE
                || membresia.getFechaVencimiento() == null
                || membresia.getFechaVencimiento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Solo se pueden solicitar bajas de membresías vigentes.");
        }
        if (solicitudRepository.existsByMembresia_IdAndEstado(
                membresiaId, EstadoSolicitudBaja.PENDIENTE)) {
            throw new IllegalArgumentException("Esta membresía ya tiene una solicitud pendiente.");
        }

        SolicitudBaja solicitud = new SolicitudBaja();
        solicitud.setCodigo(generarCodigo());
        solicitud.setMembresia(membresia);
        solicitud.setMotivo(motivoLimpio);
        solicitud.setEstado(EstadoSolicitudBaja.PENDIENTE);
        solicitud.setSolicitadoPor(recepcion);
        solicitud.setRegistradaPor(recepcion);
        LocalDate hoy = LocalDate.now();
        solicitud.setFechaSolicitud(hoy);
        solicitud.setFechaRegistro(hoy);
        SolicitudBaja registrada = solicitudRepository.save(solicitud);
        registrarMovimiento(recepcion, "BAJA_SOLICITADA", registrada);
        return registrada;
    }

    @Transactional
    public SolicitudBaja aprobarSolicitud(Long solicitudId, String correoAdministrador) {
        Usuario administrador = actorAutorizado(correoAdministrador, Rol.ADMINISTRADOR);
        if (solicitudId == null) throw new IllegalArgumentException("Selecciona una solicitud.");
        SolicitudBaja solicitud = solicitudRepository.bloquearParaAprobar(solicitudId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró una solicitud operativa con ese código."));
        if (solicitud.getEstado() != EstadoSolicitudBaja.PENDIENTE) {
            throw new IllegalArgumentException("Esta solicitud ya fue aprobada y no puede aprobarse nuevamente.");
        }
        // El identificador procede de la solicitud persistida, nunca de un parámetro HTTP.
        Membresia membresia = membresiaRepository.bloquearParaBaja(solicitud.getMembresia().getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la membresía asociada."));
        if (membresia.getEstado() == EstadoMembresia.DADA_DE_BAJA) {
            throw new IllegalArgumentException("La membresía asociada ya está dada de baja.");
        }
        membresia.setEstado(EstadoMembresia.DADA_DE_BAJA);
        membresiaRepository.save(membresia);
        solicitud.setEstado(EstadoSolicitudBaja.APROBADA);
        solicitud.setDecididaPor(administrador);
        solicitud.setFechaDecision(LocalDate.now());
        SolicitudBaja aprobada = solicitudRepository.save(solicitud);
        // Auditoría y cambios participan de la misma transacción REQUIRED.
        registrarMovimiento(administrador, "BAJA_APROBADA", aprobada);
        return aprobada;
    }

    private void registrarMovimiento(Usuario actor, String accion, SolicitudBaja solicitud) {
        movimientos.registrarComo(actor.getCorreo(), accion,
                "Solicitud " + solicitud.getCodigo() + "; membresía " + solicitud.getMembresia().getCodigo());
    }

    private Usuario actorAutorizado(String correo, Rol rol) {
        return usuarioRepository.findByCorreo(correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT))
                .filter(u -> u.isActivo() && u.getRol() == rol)
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException(
                        "No tienes permiso para realizar esta operación."));
    }

    private String generarCodigo() {
        // Reserva números de la secuencia existente: no crea ni reinicia secuencias.
        String codigo;
        do {
            codigo = String.format(Locale.ROOT, "SOL-%04d", solicitudRepository.siguienteNumeroCodigo());
        } while (solicitudRepository.existsByCodigo(codigo));
        return codigo;
    }
}
