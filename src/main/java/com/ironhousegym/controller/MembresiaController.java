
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
    private final com.ironhousegym.service.ConsultaListadosService consultas;

    private final MembresiaService membresiaService;
    private final com.ironhousegym.service.MovimientoService movimientos;

    public MembresiaController(MembresiaService membresiaService, com.ironhousegym.service.MovimientoService movimientos, com.ironhousegym.service.ConsultaListadosService consultas) {
        this.consultas=consultas;
        this.movimientos = movimientos;
        this.membresiaService = membresiaService;
    }

    @GetMapping("/membresias")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
    public String listarMembresias(Model model,@org.springframework.web.bind.annotation.RequestParam(defaultValue="") String buscar,
            @org.springframework.web.bind.annotation.RequestParam(required=false) com.ironhousegym.entity.EstadoMembresia estado,
            @org.springframework.web.bind.annotation.RequestParam(required=false) java.time.LocalDate desde,
            @org.springframework.web.bind.annotation.RequestParam(required=false) java.time.LocalDate hasta,
            @org.springframework.web.bind.annotation.RequestParam(required=false) Long tipoId,
            @org.springframework.web.bind.annotation.RequestParam(required=false) String tipo,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue="0") int pagina,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue="20") int tamano,
            jakarta.servlet.http.HttpServletRequest request) {
        var catalogo=membresiaService.listarTiposTodos();
        if(tipoId==null&&tipo!=null&&!tipo.isBlank())tipoId=catalogo.stream().filter(t->t.getNombre().equalsIgnoreCase(tipo)).map(com.ironhousegym.entity.TipoMembresiaCatalogo::getId).findFirst().orElse(null);
        var resultados=consultas.membresias(buscar,estado,desde,hasta,tipoId,pagina,tamano);
        model.addAttribute("membresias",resultados.getContent());model.addAttribute("buscar",buscar);model.addAttribute("estadoBuscado",estado);
        model.addAttribute("desde",desde);model.addAttribute("hasta",hasta);model.addAttribute("tipoId",tipoId);model.addAttribute("tiposFiltro",catalogo);
        PaginacionModelo.preparar(model,resultados,"/membresias",request);return "membresias";
    }

    @GetMapping("/membresias/nueva")
    @PreAuthorize("hasRole('RECEPCION')")
    public String mostrarFormulario(Model model) {
        prepararFormulario(model);
        return "registrar-membresia";
    }

    @PostMapping("/membresias/nueva")
    @PreAuthorize("hasRole('RECEPCION')")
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
        model.addAttribute("fechaHoy",com.ironhousegym.domain.FechaInicioMembresia.hoy().toString());
        if (!model.containsAttribute("registroMembresia")) {
            model.addAttribute(
                    "registroMembresia",
                    new RegistroMembresiaDTO()
            );
        }

        model.addAttribute(
                "clientes",
                consultas.clientesFormulario(((RegistroMembresiaDTO)model.getAttribute("registroMembresia")).getClienteId())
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
