package com.ironhousegym.controller;

import com.ironhousegym.entity.TipoMembresiaCatalogo;
import com.ironhousegym.repository.TipoMembresiaCatalogoRepository;
import com.ironhousegym.service.TipoMembresiaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Operaciones HTTP del catálogo administrativo de planes. */
@Controller
public class TipoMembresiaController {
    private final com.ironhousegym.service.ConsultaListadosService consultas;
    private final TipoMembresiaCatalogoRepository tipos;
    private final TipoMembresiaService servicio;

    public TipoMembresiaController(TipoMembresiaCatalogoRepository tipos,
            TipoMembresiaService servicio, com.ironhousegym.service.ConsultaListadosService consultas) {
        this.consultas=consultas;
        this.tipos = tipos;
        this.servicio = servicio;
    }

    @GetMapping("/tipos-membresia")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String tipos(@RequestParam(defaultValue="") String buscar,@RequestParam(defaultValue="0") int pagina,
            @RequestParam(defaultValue="20") int tamano,Model model,jakarta.servlet.http.HttpServletRequest request) {
        var resultados=consultas.tipos(buscar,false,pagina,tamano);model.addAttribute("tipos",resultados.getContent());model.addAttribute("buscar",buscar);
        PaginacionModelo.preparar(model,resultados,"/tipos-membresia",request);return "tipos-membresia";
    }
    @GetMapping("/planes-disponibles")
    @PreAuthorize("hasRole('RECEPCION')")
    public String disponibles(@RequestParam(defaultValue="") String buscar,@RequestParam(defaultValue="0") int pagina,
            @RequestParam(defaultValue="20") int tamano,Model model,jakarta.servlet.http.HttpServletRequest request) {
        var resultados=consultas.tipos(buscar,true,pagina,tamano);model.addAttribute("tipos",resultados.getContent());model.addAttribute("buscar",buscar);
        PaginacionModelo.preparar(model,resultados,"/planes-disponibles",request);return "planes-disponibles";
    }

    @GetMapping("/tipos-membresia/nuevo")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String nuevo(Model model) {
        var tipo = new TipoMembresiaCatalogo();
        tipo.setActivo(true);
        model.addAttribute("tipo", tipo);
        return "tipo-membresia-form";
    }

    @GetMapping("/tipos-membresia/{id}/editar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("tipo", tipos.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el registro.")));
        return "tipo-membresia-form";
    }

    @PostMapping("/tipos-membresia/guardar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String guardar(@ModelAttribute("tipo") TipoMembresiaCatalogo tipo,
            BindingResult resultado, Model model, RedirectAttributes flash) {
        if (resultado.hasErrors()) {
            model.addAttribute("error", "Revisa los valores del precio y la duración.");
            return "tipo-membresia-form";
        }
        try {
            servicio.guardar(tipo);
            flash.addFlashAttribute("mensajeExito", "Tipo de membresía guardado.");
            return "redirect:/tipos-membresia";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "tipo-membresia-form";
        }
    }

    @PostMapping("/tipos-membresia/{id}/estado")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String estado(@PathVariable Long id, @RequestParam boolean activo,
            RedirectAttributes flash) {
        try {
            servicio.cambiarEstado(id, activo);
            flash.addFlashAttribute("mensajeExito", activo ? "Tipo activado."
                    : "Tipo desactivado. Las membresías registradas se conservan.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/tipos-membresia";
    }
}
