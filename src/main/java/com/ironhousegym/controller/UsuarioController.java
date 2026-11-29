package com.ironhousegym.controller;

import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Controller
public class UsuarioController {
    private final com.ironhousegym.service.ConsultaListadosService consultas;
    private final UsuarioRepository usuarioRepository;
    private final com.ironhousegym.service.GestionPersonalService personal;

    public UsuarioController(UsuarioRepository usuarioRepository, com.ironhousegym.service.GestionPersonalService personal, com.ironhousegym.service.ConsultaListadosService consultas) {
        this.consultas=consultas;
        this.usuarioRepository = usuarioRepository;
        this.personal = personal;
    }

    @ModelAttribute("roles")
    public Rol[] rolesRegistrables() {
        return new Rol[]{Rol.RECEPCION, Rol.ENTRENADOR};
    }

    @GetMapping("/usuarios")
    public String listarUsuarios(@RequestParam(required=false) String buscar,
            @RequestParam(required=false) String rolFiltro,@RequestParam(required=false) String estadoFiltro,
            @RequestParam(required=false) String aviso,@RequestParam(defaultValue="0") int pagina,
            @RequestParam(defaultValue="20") int tamano,Model model,Authentication authentication,
            jakarta.servlet.http.HttpServletRequest request) {
        var resultados=consultas.usuarios(buscar,rolFiltro,estadoFiltro,pagina,tamano);
        model.addAttribute("usuarios",resultados.getContent());
        model.addAttribute("buscar",buscar==null?"":buscar);model.addAttribute("rolFiltro",rolFiltro==null?"TODOS":rolFiltro);
        model.addAttribute("estadoFiltro",estadoFiltro==null?"TODOS":estadoFiltro);model.addAttribute("todosRoles",Rol.values());
        model.addAttribute("usuarioActual",authentication==null?"":authentication.getName());
        model.addAttribute("nombreAdministrador",nombreAutenticado(authentication));model.addAttribute("mensajeToast",mensajeDesdeAviso(aviso));
        PaginacionModelo.preparar(model,resultados,"/usuarios",request);return "usuarios";
    }

    @GetMapping("/usuarios/nuevo")
    public String mostrarFormulario(Model model, Authentication authentication) {
        model.addAttribute("registroUsuario", new RegistroUsuarioDTO());
        cargarDatosCabecera(model, authentication);
        return "registrar-usuario";
    }

    @PostMapping("/usuarios/nuevo")
    public String registrarUsuario(@Valid @ModelAttribute("registroUsuario") RegistroUsuarioDTO datos,
                                   BindingResult resultado,
                                   Model model,
                                   RedirectAttributes redirectAttributes,
                                   Authentication authentication) {
        if (resultado.hasErrors()) {
            cargarDatosCabecera(model, authentication);
            return "registrar-usuario";
        }
        try {
            String temporal = personal.registrar(datos, authentication.getName());
            redirectAttributes.addFlashAttribute("correoTemporal", datos.getCorreo().trim());
            redirectAttributes.addFlashAttribute("contrasenaTemporal", temporal);
            redirectAttributes.addFlashAttribute("origenCredenciales", "registrado");
            return "redirect:/usuarios/credenciales";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarDatosCabecera(model, authentication);
            return "registrar-usuario";
        }
    }

    @GetMapping("/usuarios/credenciales")
    public String mostrarCredenciales(@ModelAttribute("correoTemporal") String correoTemporal,
                                      @ModelAttribute("contrasenaTemporal") String contrasenaTemporal,
                                      @ModelAttribute("origenCredenciales") String origenCredenciales,
                                      Model model,
                                      Authentication authentication) {
        if (correoTemporal == null || correoTemporal.isBlank()
                || contrasenaTemporal == null || contrasenaTemporal.isBlank()) {
            return "redirect:/usuarios";
        }
        model.addAttribute("nombreAdministrador", nombreAutenticado(authentication));
        return "credenciales-usuario";
    }

    @GetMapping("/usuarios/{id}/editar")
    public String mostrarEditar(@PathVariable Long id, Model model, Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el usuario seleccionado.");
            return "redirect:/usuarios";
        }
        if(usuario.getRol()!=Rol.RECEPCION&&usuario.getRol()!=Rol.ENTRENADOR)
            throw new org.springframework.security.access.AccessDeniedException("Esta cuenta no pertenece al personal modificable desde este formulario.");
        model.addAttribute("usuarioEditar", usuario);
        model.addAttribute("nombreAdministrador", nombreAutenticado(authentication));
        model.addAttribute("usuarioActual", authentication == null ? "" : authentication.getName());
        return "editar-usuario";
    }

    @PostMapping("/usuarios/{id}/editar")
    public String actualizarUsuario(@PathVariable Long id,
                                    @RequestParam String nombre,
                                    @RequestParam String correo,
                                    RedirectAttributes redirectAttributes, Authentication authentication) {
        try {
            personal.actualizar(id, nombre, correo, authentication.getName());
            redirectAttributes.addAttribute("aviso", "editado");
            return "redirect:/usuarios";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/usuarios/" + id + "/editar";
        }
    }

    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam boolean activo,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        try {
            personal.cambiarEstado(id, activo, authentication.getName());
            redirectAttributes.addAttribute("aviso", activo ? "activado" : "desactivado");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/restablecer")
    public String restablecerContrasena(@PathVariable Long id, RedirectAttributes redirectAttributes, Authentication authentication) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el usuario seleccionado.");
            return "redirect:/usuarios";
        }
        try {
            String temporal = personal.restablecer(id, authentication.getName());
            redirectAttributes.addFlashAttribute("correoTemporal", usuario.getCorreo());
            redirectAttributes.addFlashAttribute("contrasenaTemporal", temporal);
            redirectAttributes.addFlashAttribute("origenCredenciales", "restablecido");
            return "redirect:/usuarios/credenciales";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/usuarios";
        }
    }

    private String nombreAutenticado(Authentication authentication) {
        if (authentication == null) return "Administrador";
        return usuarioRepository.findByCorreo(authentication.getName())
                .map(Usuario::getNombre).orElse("Administrador");
    }

    private void cargarDatosCabecera(Model model, Authentication authentication) {
        model.addAttribute("nombreAdministrador", nombreAutenticado(authentication));
        model.addAttribute("usuarioActual", authentication == null ? "" : authentication.getName());
    }

    private String mensajeDesdeAviso(String aviso) {
        if (aviso == null) return null;
        return switch (aviso) {
            case "registrado" -> "Usuario registrado. Se generó una contraseña temporal para entregar.";
            case "restablecido" -> "Contraseña temporal restablecida correctamente.";
            case "activado" -> "Usuario activado correctamente.";
            case "desactivado" -> "Usuario desactivado correctamente.";
            case "editado" -> "Datos del usuario actualizados correctamente.";
            default -> null;
        };
    }
}
