package com.ironhousegym.controller;

import com.ironhousegym.entity.SolicitudBaja;
import com.ironhousegym.service.SolicitudBajaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SolicitudBajaController {

    private final SolicitudBajaService solicitudService;
    private final com.ironhousegym.service.MovimientoService movimientos;

    public SolicitudBajaController(SolicitudBajaService solicitudService, com.ironhousegym.service.MovimientoService movimientos) {
        this.movimientos = movimientos;
        this.solicitudService = solicitudService;
    }

    @GetMapping("/solicitudes-baja")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCION')")
    public String listar(Model model, Authentication authentication) {
        boolean esAdministrador = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority()));
        model.addAttribute("solicitudes", solicitudService.listarSolicitudes());
        model.addAttribute("esAdministrador", esAdministrador);
        return "solicitudes-baja";
    }

    @GetMapping("/solicitudes-baja/nueva")
    @PreAuthorize("hasRole('RECEPCION')")
    public String nueva(Model model) {
        cargarFormulario(model);
        return "registrar-solicitud-baja";
    }

    @PostMapping("/solicitudes-baja/nueva")
    @PreAuthorize("hasRole('RECEPCION')")
    public String registrar(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long membresiaId,
            @RequestParam(required = false) String motivo,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            SolicitudBaja solicitud = solicitudService.registrarSolicitud(
                    clienteId, membresiaId, motivo, authentication.getName());
            movimientos.registrar("BAJA_SOLICITADA","Solicitud "+solicitud.getCodigo());
            redirectAttributes.addFlashAttribute(
                    "mensajeExito", "La solicitud " + solicitud.getCodigo()
                            + " se registró y quedó pendiente de aprobación.");
            return "redirect:/solicitudes-baja";
        } catch (IllegalArgumentException ex) {
            cargarFormulario(model);
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("clienteIdSeleccionado", clienteId);
            model.addAttribute("membresiaIdSeleccionada", membresiaId);
            model.addAttribute("motivoIngresado", motivo);
            return "registrar-solicitud-baja";
        }
    }

    @GetMapping("/solicitudes-baja/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCION')")
    public String detalle(@PathVariable Long id, Model model, Authentication authentication) {
        try {
            model.addAttribute("solicitud", solicitudService.obtenerSolicitud(id));
            model.addAttribute("esAdministrador", authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority())));
            return "detalle-solicitud-baja";
        } catch (IllegalArgumentException ex) {
            return "redirect:/solicitudes-baja";
        }
    }

    @PostMapping("/solicitudes-baja/{id}/decision")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String decidir(
            @PathVariable Long id,
            @RequestParam String decision,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            SolicitudBaja solicitud = solicitudService.decidirSolicitud(
                    id, decision, authentication.getName());
            movimientos.registrar("BAJA_"+solicitud.getEstado().name(),"Solicitud "+solicitud.getCodigo());
            String mensaje = solicitud.getEstado().name().equals("APROBADA")
                    ? "Solicitud aprobada. La membresía asociada quedó dada de baja."
                    : "Solicitud rechazada. La membresía se mantiene sin cambios.";
            redirectAttributes.addFlashAttribute("mensajeExito", mensaje);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/solicitudes-baja";
    }

    private void cargarFormulario(Model model) {
        model.addAttribute("clientes", solicitudService.listarClientesActivos());
        model.addAttribute("membresiasVigentes", solicitudService.listarMembresiasVigentes());
    }
}
