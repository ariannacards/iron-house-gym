package com.ironhousegym.controller;

import com.ironhousegym.dto.ComunicadoForm;
import com.ironhousegym.service.ComunicadoService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ComunicadoController {
    private final ComunicadoService servicio;
    public ComunicadoController(ComunicadoService servicio) { this.servicio = servicio; }
    @InitBinder("comunicadoForm")
    void campos(WebDataBinder binder) { binder.setAllowedFields("titulo", "contenido", "fechaReferencia"); }
    @ModelAttribute("esAdministrador")
    boolean administrador(Authentication auth) { return auth != null && servicio.esAdministrador(auth.getName()); }
    @GetMapping("/comunicados")
    public String listar(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano, Authentication auth, Model model, jakarta.servlet.http.HttpServletRequest request) {
        var result = servicio.listar(auth.getName(), pagina, tamano);
        model.addAttribute("comunicados", result.getContent()); PaginacionModelo.preparar(model,result,"/comunicados",request);
        return "comunicados";
    }
    @GetMapping("/comunicados/nuevo") @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String nuevo(Model model) {
        if (!model.containsAttribute("comunicadoForm")) model.addAttribute("comunicadoForm", new ComunicadoForm());
        model.addAttribute("edicion", false); return "comunicado-form";
    }
    @GetMapping("/comunicados/{id}")
    public String detalle(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("comunicado", servicio.consultar(id, auth.getName())); return "comunicado-detalle";
    }
    @GetMapping("/comunicados/{id}/editar") @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String editar(@PathVariable Long id, Authentication auth, Model model) {
        if (!model.containsAttribute("comunicadoForm")) model.addAttribute("comunicadoForm", servicio.formulario(id, auth.getName()));
        model.addAttribute("edicion", true); model.addAttribute("comunicadoId", id); return "comunicado-form";
    }
    @PostMapping("/comunicados/nuevo") @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String publicar(@Valid @ModelAttribute("comunicadoForm") ComunicadoForm form,
            BindingResult errors, Authentication auth, Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) return nuevo(model);
        try { servicio.publicar(form, auth.getName()); flash.addFlashAttribute("mensajeExito", "Comunicado publicado."); return "redirect:/comunicados"; }
        catch (IllegalArgumentException ex) { model.addAttribute("error", ex.getMessage()); return nuevo(model); }
    }
    @PostMapping("/comunicados/{id}/editar") @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String guardar(@PathVariable Long id, @Valid @ModelAttribute("comunicadoForm") ComunicadoForm form,
            BindingResult errors, Authentication auth, Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) return editar(id, auth, model);
        try { servicio.actualizar(id, form, auth.getName()); flash.addFlashAttribute("mensajeExito", "Comunicado actualizado."); return "redirect:/comunicados/" + id; }
        catch (IllegalArgumentException ex) { model.addAttribute("error", ex.getMessage()); return editar(id, auth, model); }
    }
    @PostMapping("/comunicados/{id}/retirar") @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String retirar(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try { servicio.retirar(id, auth.getName()); flash.addFlashAttribute("mensajeExito", "Comunicado retirado."); }
        catch (IllegalArgumentException ex) { flash.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/comunicados";
    }
}
