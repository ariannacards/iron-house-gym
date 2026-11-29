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
    private final com.ironhousegym.service.ConsultaListadosService consultas;

    private final SolicitudBajaService solicitudService;

    public SolicitudBajaController(SolicitudBajaService solicitudService, com.ironhousegym.service.ConsultaListadosService consultas) {
        this.consultas=consultas;
        this.solicitudService = solicitudService;
    }

    @GetMapping("/solicitudes-baja")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
    public String listar(Model model,Authentication authentication,
            @RequestParam(defaultValue="") String buscar,@RequestParam(required=false) com.ironhousegym.entity.EstadoSolicitudBaja estado,
            @RequestParam(required=false) java.time.LocalDate desde,@RequestParam(required=false) java.time.LocalDate hasta,
            @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="20") int tamano,
            jakarta.servlet.http.HttpServletRequest request) {
        var resultados=consultas.solicitudes(buscar,estado,desde,hasta,pagina,tamano);
        model.addAttribute("solicitudes",resultados.getContent());model.addAttribute("buscar",buscar);
        model.addAttribute("estado",estado);model.addAttribute("desde",desde);model.addAttribute("hasta",hasta);
        model.addAttribute("esAdministrador",authentication.getAuthorities().stream().anyMatch(a->"ROLE_ADMINISTRADOR".equals(a.getAuthority())));
        model.addAttribute("historicas",solicitudService.listarHistoricas());
        PaginacionModelo.preparar(model,resultados,"/solicitudes-baja",request);return "solicitudes-baja";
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
            redirectAttributes.addFlashAttribute(
                    "mensajeExito", "La solicitud " + solicitud.getCodigo()
                            + " se registró y quedó pendiente de aprobación.");
            return "redirect:/solicitudes-baja";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("clienteIdSeleccionado", clienteId);
            model.addAttribute("membresiaIdSeleccionada", membresiaId);
            model.addAttribute("motivoIngresado", motivo);
            cargarFormulario(model);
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

    @PostMapping("/solicitudes-baja/{id}/aprobar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String aprobar(@PathVariable Long id, Authentication authentication,
                          RedirectAttributes redirectAttributes) {
        try {
            solicitudService.aprobarSolicitud(id, authentication.getName());
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Solicitud aprobada. La membresía asociada quedó dada de baja.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/solicitudes-baja";
    }

    private void cargarFormulario(Model model) {
        Long id=(Long)model.getAttribute("clienteIdSeleccionado");
        model.addAttribute("clientes", consultas.clientesFormulario(id));
        model.addAttribute("membresiasVigentes", solicitudService.vigentesDelCliente(id));
    }
}
