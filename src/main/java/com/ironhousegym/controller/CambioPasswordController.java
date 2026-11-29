
package com.ironhousegym.controller;

import com.ironhousegym.dto.CambiarPasswordDTO;
import com.ironhousegym.service.UsuarioService;
import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CambioPasswordController {

    @ModelAttribute("cambioObligatorio")
    public boolean cambioObligatorio(jakarta.servlet.http.HttpServletRequest request) {
        return Boolean.TRUE.equals(request.getAttribute("cambioPasswordObligatorio"));
    }

    private final UsuarioService usuarioService;

    public CambioPasswordController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/cambiar-password")
    public String mostrarFormulario(Model model) {
        if (!model.containsAttribute("cambiarPasswordDTO")) {
            model.addAttribute(
                    "cambiarPasswordDTO",
                    new CambiarPasswordDTO()
            );
        }

        return "cambiar-password";
    }

    @PostMapping("/cambiar-password")
    public String cambiarPassword(
            @Valid @ModelAttribute("cambiarPasswordDTO")
            CambiarPasswordDTO datos,
            BindingResult resultado,
            Authentication autenticacion,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (resultado.hasErrors()) {
            return "cambiar-password";
        }

        try {
            usuarioService.cambiarPassword(
                    autenticacion.getName(),
                    datos
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Tu contraseña se actualizó correctamente."
            );

            return "redirect:/";

        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "cambiar-password";
        }
    }
}
