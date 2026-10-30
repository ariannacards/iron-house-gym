package com.ironhousegym.controller;

import com.ironhousegym.entity.EstadoMembresia;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.MembresiaRepository;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.List;

@Controller
public class InicioController {
    private final UsuarioRepository usuarioRepository;
    private final MembresiaRepository membresiaRepository;
    private final com.ironhousegym.repository.SolicitudBajaRepository solicitudes;

    public InicioController(UsuarioRepository usuarioRepository,
                            MembresiaRepository membresiaRepository, com.ironhousegym.repository.SolicitudBajaRepository solicitudes) {
        this.solicitudes = solicitudes;
        this.usuarioRepository = usuarioRepository;
        this.membresiaRepository = membresiaRepository;
    }

    @GetMapping("/")
    public String mostrarInicio(Model model, Authentication authentication) {
        if(authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ENTRENADOR")))return "redirect:/mis-clientes";
        if(authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_CLIENTE")))return "redirect:/mis-rutinas";
        List<Usuario> usuarios = usuarioRepository.findAll();
        List<Membresia> membresias = membresiaRepository.findAll();

        long usuariosActivos = usuarios.stream().filter(Usuario::isActivo).count();
        long clientesRegistrados = usuarios.stream().filter(u -> u.getRol() == Rol.CLIENTE).count();
        long membresiasVigentes = membresias.stream().filter(m ->
                m.getEstado() == EstadoMembresia.VIGENTE
                        && (m.getFechaVencimiento() == null || !m.getFechaVencimiento().isBefore(LocalDate.now())))
                .count();
        long membresiasVencidas = membresias.stream().filter(m ->
                m.getEstado() == EstadoMembresia.VENCIDA
                        || (m.getEstado()==EstadoMembresia.VIGENTE && m.getFechaVencimiento() != null && m.getFechaVencimiento().isBefore(LocalDate.now())))
                .count();

        model.addAttribute("usuariosActivos", usuariosActivos);
        model.addAttribute("clientesRegistrados", clientesRegistrados);
        model.addAttribute("membresiasVigentes", membresiasVigentes);
        model.addAttribute("membresiasVencidas", membresiasVencidas);
        model.addAttribute("nombreUsuarioInicio", nombreAutenticado(authentication));
        var bajas=solicitudes.findAllByOrderByIdDesc();
        model.addAttribute("solicitudesPendientes",bajas.stream().filter(s->s.getEstado()==com.ironhousegym.entity.EstadoSolicitudBaja.PENDIENTE).count());
        model.addAttribute("solicitudesRecientes",bajas.stream().limit(5).toList());
        return "inicio";
    }

    private String nombreAutenticado(Authentication authentication) {
        if (authentication == null) return "Usuario";
        return usuarioRepository.findByCorreo(authentication.getName())
                .map(Usuario::getNombre)
                .orElse(authentication.getName());
    }
}
