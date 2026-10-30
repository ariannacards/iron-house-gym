package com.ironhousegym.controller;

import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.UsuarioAdminService;
import com.ironhousegym.service.UsuarioService;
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
    private final UsuarioRepository usuarioRepository;
    private final com.ironhousegym.service.MovimientoService movimientos;
    private final UsuarioService usuarioService;
    private final UsuarioAdminService usuarioAdminService;

    public UsuarioController(UsuarioRepository usuarioRepository,
                             UsuarioService usuarioService,
                             UsuarioAdminService usuarioAdminService, com.ironhousegym.service.MovimientoService movimientos) {
        this.movimientos = movimientos;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.usuarioAdminService = usuarioAdminService;
    }

    @ModelAttribute("roles")
    public Rol[] rolesRegistrables() {
        return new Rol[]{Rol.RECEPCION, Rol.ENTRENADOR};
    }

    @GetMapping("/usuarios")
    public String listarUsuarios(@RequestParam(required = false) String buscar,
                                 @RequestParam(required = false) String rolFiltro,
                                 @RequestParam(required = false) String estadoFiltro,
                                 @RequestParam(required = false) String aviso,
                                 Model model,
                                 Authentication authentication) {
        List<Usuario> usuarios = usuarioRepository.findAll().stream()
                .sorted(Comparator.comparing(Usuario::getId))
                .collect(Collectors.toList());

        if (buscar != null && !buscar.isBlank()) {
            String criterio = buscar.trim().toLowerCase(Locale.ROOT);
            usuarios = usuarios.stream().filter(u ->
                    (u.getNombre() != null && u.getNombre().toLowerCase(Locale.ROOT).contains(criterio))
                    || (u.getCorreo() != null && u.getCorreo().toLowerCase(Locale.ROOT).contains(criterio))
                    || (u.getCodigo() != null && u.getCodigo().toLowerCase(Locale.ROOT).contains(criterio)))
                    .collect(Collectors.toList());
        }
        if (rolFiltro != null && !rolFiltro.isBlank() && !"TODOS".equalsIgnoreCase(rolFiltro)) {
            try {
                Rol rol = Rol.valueOf(rolFiltro.trim().toUpperCase(Locale.ROOT));
                usuarios = usuarios.stream().filter(u -> u.getRol() == rol).collect(Collectors.toList());
            } catch (IllegalArgumentException ignored) {
                rolFiltro = "TODOS";
            }
        }
        if ("ACTIVO".equalsIgnoreCase(estadoFiltro)) {
            usuarios = usuarios.stream().filter(Usuario::isActivo).collect(Collectors.toList());
        } else if ("INACTIVO".equalsIgnoreCase(estadoFiltro)) {
            usuarios = usuarios.stream().filter(u -> !u.isActivo()).collect(Collectors.toList());
        }

        model.addAttribute("usuarios", usuarios);
        model.addAttribute("buscar", buscar == null ? "" : buscar);
        model.addAttribute("rolFiltro", rolFiltro == null || rolFiltro.isBlank() ? "TODOS" : rolFiltro);
        model.addAttribute("estadoFiltro", estadoFiltro == null || estadoFiltro.isBlank() ? "TODOS" : estadoFiltro);
        model.addAttribute("todosRoles", Rol.values());
        model.addAttribute("usuarioActual", authentication == null ? "" : authentication.getName());
        model.addAttribute("nombreAdministrador", nombreAutenticado(authentication));
        model.addAttribute("mensajeToast", mensajeDesdeAviso(aviso));
        return "usuarios";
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
            String temporal = usuarioService.registrarUsuario(datos);
            movimientos.registrar("USUARIO_CREADO","Cuenta de "+datos.getRol());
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
        model.addAttribute("usuarioEditar", usuario);
        model.addAttribute("nombreAdministrador", nombreAutenticado(authentication));
        model.addAttribute("usuarioActual", authentication == null ? "" : authentication.getName());
        return "editar-usuario";
    }

    @PostMapping("/usuarios/{id}/editar")
    public String actualizarUsuario(@PathVariable Long id,
                                    @RequestParam String nombre,
                                    @RequestParam String correo,
                                    RedirectAttributes redirectAttributes) {
        try {
            usuarioAdminService.actualizarDatos(id, nombre, correo);
            movimientos.registrar("USUARIO_EDITADO","Usuario #"+id);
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
            usuarioAdminService.cambiarEstado(id, activo, authentication == null ? null : authentication.getName());
            movimientos.registrar(activo?"USUARIO_ACTIVADO":"USUARIO_DESACTIVADO","Usuario #"+id);
            redirectAttributes.addAttribute("aviso", activo ? "activado" : "desactivado");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/restablecer")
    public String restablecerContrasena(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró el usuario seleccionado.");
            return "redirect:/usuarios";
        }
        try {
            String temporal = usuarioAdminService.restablecerContrasenaTemporal(id);
            movimientos.registrar("ACCESO_RESTABLECIDO","Usuario #"+id);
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
