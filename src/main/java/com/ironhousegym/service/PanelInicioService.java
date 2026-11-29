package com.ironhousegym.service;

import com.ironhousegym.dto.PanelInicioDTO;
import com.ironhousegym.dto.PanelInicioDTO.*;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultas del Inicio. Reutiliza las reglas de alcance de los módulos existentes. */
@Service
@Transactional(readOnly = true)
public class PanelInicioService {
    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final SolicitudBajaRepository solicitudes;
    private final EntrenamientoService entrenamiento;
    private final ResumenClienteService resumen;

    public PanelInicioService(UsuarioRepository usuarios, MembresiaRepository membresias,
            SolicitudBajaRepository solicitudes, EntrenamientoService entrenamiento,
            ResumenClienteService resumen) {
        this.usuarios = usuarios;
        this.membresias = membresias;
        this.solicitudes = solicitudes;
        this.entrenamiento = entrenamiento;
        this.resumen = resumen;
    }

    public PanelInicioDTO consultar(String correo) {
        var actor = usuarios.findByCorreo(correo).filter(Usuario::isActivo)
                .orElseThrow(() -> new AccessDeniedException("No tienes acceso al panel."));
        if (actor.getRol() == null) throw new AccessDeniedException("No tienes acceso al panel.");
        return switch (actor.getRol()) {
            case ADMINISTRADOR, RECEPCION -> operaciones(actor);
            case ENTRENADOR -> entrenador(actor);
            case CLIENTE -> cliente(actor);
        };
    }

    private PanelInicioDTO operaciones(Usuario actor) {
        var cuentas = usuarios.findAll();
        var planes = membresias.findAllByOrderByIdDesc();
        var bajas = solicitudes.findAllByOrderByIdDesc();
        List<Indicador> tarjetas = new ArrayList<>();
        boolean administrador = actor.getRol() == Rol.ADMINISTRADOR;
        if (administrador) {
            tarjetas.add(new Indicador("usuarios-total", "Usuarios registrados", cuentas.size(),
                    "Cuentas de los cuatro roles", "/usuarios"));
            tarjetas.add(new Indicador("usuarios-activos", "Usuarios activos",
                    cuentas.stream().filter(Usuario::isActivo).count(), "Cuentas habilitadas", "/usuarios"));
        }
        tarjetas.add(new Indicador("clientes", "Clientes registrados",
                cuentas.stream().filter(u -> u.getRol() == Rol.CLIENTE).count(), "Total de cuentas de Cliente", "/clientes"));
        for (var estado : EstadoMembresia.values()) {
            String clave = switch (estado) {
                case VIGENTE -> "vigentes";
                case VENCIDA -> "vencidas";
                case DADA_DE_BAJA -> "baja";
            };
            String etiqueta = switch (estado) {
                case VIGENTE -> "Membresías vigentes";
                case VENCIDA -> "Membresías vencidas";
                case DADA_DE_BAJA -> "Membresías dadas de baja";
            };
            tarjetas.add(new Indicador("membresias-" + clave, etiqueta,
                    planes.stream().filter(m -> m.getEstado() == estado).count(),
                    "Según el estado efectivo de la membresía", "/membresias?estado=" + estado.name()));
        }
        var recientes = administrador ? bajas : bajas.stream()
                .filter(s -> s.getRegistradaPor().getId().equals(actor.getId())).toList();
        if (!administrador) tarjetas.add(new Indicador("bajas-registradas", "Solicitudes registradas por ti",
                recientes.size(), "Registradas con tu cuenta de Recepción", "/solicitudes-baja"));
        tarjetas.add(new Indicador("bajas-pendientes", "Bajas pendientes",
                bajas.stream().filter(s -> s.getEstado() == EstadoSolicitudBaja.PENDIENTE).count(),
                "Esperan revisión del Administrador", "/solicitudes-baja"));
        var lista = recientes.stream().limit(5).map(s -> new Solicitud(s.getId(), s.getCodigo(),
                s.getMembresia().getCliente().getNombre(), s.getFechaSolicitud(), s.getEstado().name())).toList();
        return new PanelInicioDTO(actor.getNombre(), actor.getRol(), tarjetas, lista, null, null, null, false);
    }

    private PanelInicioDTO entrenador(Usuario actor) {
        long asignados = entrenamiento.clientesAsignados(actor).size();
        var rutinas = entrenamiento.rutinasEntrenador(actor);
        var confirmados = entrenamiento.seguimiento(actor);
        var tarjetas = List.of(
                new Indicador("clientes-asignados", "Clientes asignados", asignados, "Asignaciones vigentes, sin duplicar clientes", "/mis-clientes"),
                new Indicador("rutinas-borrador", "Rutinas en borrador", rutinas.stream().filter(r -> "BORRADOR".equals(r.getEstado())).count(), "Tus rutinas de clientes asignados", "/rutinas"),
                new Indicador("rutinas-publicadas", "Rutinas publicadas", rutinas.stream().filter(r -> "PUBLICADA".equals(r.getEstado())).count(), "Tus rutinas de clientes asignados", "/rutinas"),
                new Indicador("entrenamientos-confirmados", "Entrenamientos confirmados", confirmados.size(), "Disponibles en tu seguimiento autorizado", "/seguimiento"));
        return new PanelInicioDTO(actor.getNombre(), actor.getRol(), tarjetas, List.of(), null, null, null, false);
    }

    private PanelInicioDTO cliente(Usuario actor) {
        var hoy = BitacoraClienteService.hoy();
        var confirmados = entrenamiento.historial(actor).stream()
                .filter(s -> "COMPLETADO".equals(s.getEstado()) && !s.getFecha().isAfter(hoy)).toList();
        var desde = confirmados.stream().map(SesionEntrenamiento::getFecha).min(java.time.LocalDate::compareTo).orElse(hoy);
        var datos = resumen.calcular(actor, desde, hoy);
        var tarjetas = List.of(
                new Indicador("entrenamientos-confirmados", "Entrenamientos confirmados", datos.sesiones(), "Tus sesiones confirmadas hasta hoy", "/mi-historial"),
                new Indicador("ejercicios", "Ejercicios registrados", datos.ejercicios(), "Ejercicios distintos con resultados estructurados", "/mi-progreso"),
                new Indicador("series", "Series realizadas", datos.series(), "Solo resultados confirmados", "/mi-progreso"),
                new Indicador("repeticiones", "Repeticiones realizadas", datos.repeticiones(), "Solo resultados confirmados", "/mi-progreso"));
        var publicadas = entrenamiento.rutinasCliente(actor);
        var rutina = publicadas.isEmpty() ? null : new RutinaResumen(publicadas.getFirst().getId(),
                publicadas.getFirst().getTitulo(), publicadas.getFirst().getPrograma());
        var ultimo = confirmados.isEmpty() ? null : new EntrenamientoResumen(confirmados.getFirst().getId(),
                confirmados.getFirst().getFecha(), confirmados.getFirst().getRutina().getTitulo());
        var historial = entrenamiento.membresiasCliente(actor);
        var vigente = historial.stream().filter(m -> m.getEstado() == EstadoMembresia.VIGENTE && !m.getFechaInicio().isAfter(hoy)).findFirst()
                .orElseGet(() -> historial.stream().filter(m -> m.getEstado() == EstadoMembresia.VIGENTE).findFirst()
                        .orElse(historial.isEmpty() ? null : historial.getFirst()));
        MembresiaResumen membresia = null;
        if (vigente != null) {
            String plan = vigente.getTipoCatalogo() != null ? vigente.getTipoCatalogo().getNombre()
                    : vigente.getTipo() != null ? vigente.getTipo().getEtiqueta() : "Plan histórico";
            membresia = new MembresiaResumen(vigente.getId(), plan, vigente.getEstado().name(),
                    vigente.getFechaInicio(), vigente.getFechaVencimiento());
        }
        return new PanelInicioDTO(actor.getNombre(), actor.getRol(), tarjetas, List.of(), rutina,
                ultimo, membresia, datos.evolucionDisponible());
    }
}
