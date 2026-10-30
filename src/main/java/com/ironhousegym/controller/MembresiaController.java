
package com.ironhousegym.controller;

import com.ironhousegym.dto.RegistroMembresiaDTO;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.service.MembresiaService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;

@Controller
public class MembresiaController {

    private final MembresiaService membresiaService;
    private final com.ironhousegym.service.MovimientoService movimientos;

    public MembresiaController(MembresiaService membresiaService, com.ironhousegym.service.MovimientoService movimientos) {
        this.movimientos = movimientos;
        this.membresiaService = membresiaService;
    }

    @GetMapping("/membresias")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCION')")
    public String listarMembresias(Model model) {
        model.addAttribute(
                "membresias",
                membresiaService.listarMembresias()
        );

        return "membresias";
    }

    @GetMapping("/membresias/nueva")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCION')")
    public String mostrarFormulario(Model model) {
        prepararFormulario(model);
        return "registrar-membresia";
    }

    @PostMapping("/membresias/nueva")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCION')")
    public String registrarMembresia(
            @Valid @ModelAttribute("registroMembresia")
            RegistroMembresiaDTO datos,
            BindingResult resultado,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (resultado.hasErrors()) {
            prepararFormulario(model);
            return "registrar-membresia";
        }

        try {
            membresiaService.registrarDesdeCatalogo(
                    datos.getClienteId(),
                    datos.getEntrenadorId(),
                    datos.getTipoCatalogoId(),
                    datos.getFechaInicio()
            );

            movimientos.registrar("MEMBRESIA_REGISTRADA","Cliente #"+datos.getClienteId());
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La membresía se registró correctamente."
            );

            return "redirect:/membresias";

        } catch (IllegalArgumentException ex) {
            prepararFormulario(model);
            model.addAttribute("error", ex.getMessage());
            return "registrar-membresia";
        }
    }

    private void prepararFormulario(Model model) {
        if (!model.containsAttribute("registroMembresia")) {
            model.addAttribute(
                    "registroMembresia",
                    new RegistroMembresiaDTO()
            );
        }

        model.addAttribute(
                "clientes",
                membresiaService.listarClientes()
        );

        model.addAttribute(
                "entrenadores",
                membresiaService.listarEntrenadores()
        );

        model.addAttribute("tiposCatalogo", membresiaService.listarTiposActivos());
        model.addAttribute(
                "tiposMembresia",
                Arrays.asList(TipoMembresia.values())
        );
    }
}
