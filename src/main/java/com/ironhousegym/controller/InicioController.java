package com.ironhousegym.controller;

import com.ironhousegym.service.PanelInicioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {
    private final PanelInicioService paneles;
    public InicioController(PanelInicioService paneles) { this.paneles = paneles; }

    @GetMapping("/")
    public String mostrarInicio(Model model, Authentication authentication) {
        var panel = paneles.consultar(authentication.getName());
        model.addAttribute("panel", panel);
        model.addAttribute("nombreUsuarioInicio", panel.nombre());
        return switch (panel.rol()) {
            case ADMINISTRADOR, RECEPCION -> "inicio";
            case ENTRENADOR -> "inicio-entrenador";
            case CLIENTE -> "inicio-cliente";
        };
    }
}
