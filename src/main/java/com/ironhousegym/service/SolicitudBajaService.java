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

    public SolicitudBajaService(
            SolicitudBajaRepository solicitudRepository,
            MembresiaRepository membresiaRepository,
            UsuarioRepository usuarioRepository) {
        this.solicitudRepository = solicitudRepository;
        this.membresiaRepository = membresiaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<SolicitudBaja> listarSolicitudes() {
        return solicitudRepository.findAllByOrderByIdDesc();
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

        Usuario cliente = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el cliente seleccionado."));
        if (cliente.getRol() != Rol.CLIENTE || !cliente.isActivo()) {
            throw new IllegalArgumentException("El usuario seleccionado no es un cliente activo.");
        }

        Membresia membresia = membresiaRepository.findById(membresiaId)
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

        Usuario recepcion = usuarioRepository.findByCorreo(
                        correoRecepcion == null ? "" : correoRecepcion.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("No se pudo identificar al usuario de recepción."));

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
        return solicitudRepository.save(solicitud);
    }

    @Transactional
    public SolicitudBaja decidirSolicitud(Long solicitudId, String decision, String correoAdministrador) {
        SolicitudBaja solicitud = solicitudRepository.buscarConDetallesPorId(solicitudId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la solicitud indicada."));

        if (solicitud.getEstado() != EstadoSolicitudBaja.PENDIENTE) {
            throw new IllegalArgumentException("Esta solicitud ya fue atendida.");
        }

        EstadoSolicitudBaja estado;
        if ("APROBAR".equalsIgnoreCase(decision)) {
            estado = EstadoSolicitudBaja.APROBADA;
        } else if ("RECHAZAR".equalsIgnoreCase(decision)) {
            estado = EstadoSolicitudBaja.RECHAZADA;
        } else {
            throw new IllegalArgumentException("Selecciona aprobar o rechazar la solicitud.");
        }

        Usuario administrador = usuarioRepository.findByCorreo(
                        correoAdministrador == null ? "" : correoAdministrador.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("No se pudo identificar al administrador."));
        if (administrador.getRol() != Rol.ADMINISTRADOR || !administrador.isActivo()) {
            throw new IllegalArgumentException("Solo un administrador activo puede decidir la solicitud.");
        }

        if (estado == EstadoSolicitudBaja.APROBADA) {
            Membresia membresia = solicitud.getMembresia();
            membresia.setEstado(EstadoMembresia.DADA_DE_BAJA);
            membresiaRepository.save(membresia);
        }

        solicitud.setEstado(estado);
        solicitud.setDecididaPor(administrador);
        solicitud.setFechaDecision(LocalDate.now());
        return solicitudRepository.save(solicitud);
    }

    private String generarCodigo() {
        long numero = 1;
        while (true) {
            String codigo = String.format("SOL-%04d", numero);
            boolean existe = solicitudRepository.findAll().stream()
                    .anyMatch(s -> codigo.equals(s.getCodigo()));
            if (!existe) {
                return codigo;
            }
            numero++;
        }
    }
}
