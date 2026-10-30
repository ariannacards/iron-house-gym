package com.ironhousegym.controller;

import com.ironhousegym.dto.RegistroClienteWizardDTO;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.MembresiaService;
import com.ironhousegym.service.RegistroClienteCompletoResultado;
import com.ironhousegym.service.RegistroClienteCompletoService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Controller
public class ClienteController {

    private final UsuarioRepository usuarioRepository;
    private final com.ironhousegym.service.MovimientoService movimientos;
    private final MembresiaService membresiaService;
    private final RegistroClienteCompletoService registroClienteService;

    public ClienteController(
            UsuarioRepository usuarioRepository,
            MembresiaService membresiaService,
            RegistroClienteCompletoService registroClienteService, com.ironhousegym.service.MovimientoService movimientos) {
        this.movimientos = movimientos;
        this.usuarioRepository = usuarioRepository;
        this.membresiaService = membresiaService;
        this.registroClienteService = registroClienteService;
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCION')")
    public String listarClientes(
            @RequestParam(required = false) String buscar,
            Model model) {
        String termino = buscar == null ? "" : buscar.trim().toLowerCase(Locale.ROOT);
        List<Usuario> clientes = usuarioRepository.findAll().stream()
                .filter(usuario -> usuario.getRol() == Rol.CLIENTE)
                .filter(usuario -> termino.isBlank()
                        || contiene(usuario.getNombre(), termino)
                        || contiene(usuario.getCorreo(), termino)
                        || contiene(usuario.getDocumento(), termino)
                        || contiene(usuario.getCodigo(), termino))
                .sorted(Comparator.comparing(Usuario::getNombre,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();

        model.addAttribute("clientes", clientes);
        model.addAttribute("buscar", buscar == null ? "" : buscar);
        model.addAttribute("cantidadClientes", clientes.size());
        return "clientes";
    }

    @GetMapping("/clientes/nuevo")
    @PreAuthorize("hasRole('RECEPCION')")
    public String mostrarFormulario(Model model) {
        RegistroClienteWizardDTO dto = new RegistroClienteWizardDTO();
        dto.setFechaInicio(LocalDate.now());
        model.addAttribute("registroCliente", dto);
        model.addAttribute("pasoInicial", 1);
        prepararCatalogos(model);
        return "registrar-cliente";
    }

    @PostMapping("/clientes/nuevo")
    @PreAuthorize("hasRole('RECEPCION')")
    public String registrarCliente(
            @Valid @ModelAttribute("registroCliente") RegistroClienteWizardDTO datos,
            BindingResult resultado,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (resultado.hasErrors()) {
            prepararCatalogos(model);
            model.addAttribute("pasoInicial", determinarPaso(resultado));
            return "registrar-cliente";
        }

        try {
            RegistroClienteCompletoResultado registro = registroClienteService.registrar(datos);
            movimientos.registrar("CLIENTE_REGISTRADO","Cliente "+registro.clienteCodigo()+", membresía "+registro.membresiaCodigo());
            redirectAttributes.addFlashAttribute("clienteCodigo", registro.clienteCodigo());
            redirectAttributes.addFlashAttribute("clienteNombre", registro.clienteNombre());
            redirectAttributes.addFlashAttribute("clienteCorreo", registro.clienteCorreo());
            redirectAttributes.addFlashAttribute("membresiaCodigo", registro.membresiaCodigo());
            redirectAttributes.addFlashAttribute("membresiaTipo", registro.membresiaTipo());
            redirectAttributes.addFlashAttribute("fechaVencimiento",
                    registro.fechaVencimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            redirectAttributes.addFlashAttribute("contrasenaTemporal", registro.contrasenaTemporal());
            return "redirect:/clientes/confirmacion";
        } catch (IllegalArgumentException ex) {
            prepararCatalogos(model);
            model.addAttribute("pasoInicial", 1);
            model.addAttribute("error", ex.getMessage());
            return "registrar-cliente";
        }
    }

    @GetMapping("/clientes/confirmacion")
    @PreAuthorize("hasRole('RECEPCION')")
    public String confirmarRegistro(
            @ModelAttribute("clienteCodigo") String clienteCodigo,
            @ModelAttribute("clienteCorreo") String clienteCorreo,
            @ModelAttribute("contrasenaTemporal") String contrasenaTemporal) {
        if (clienteCodigo == null || clienteCodigo.isBlank()
                || clienteCorreo == null || clienteCorreo.isBlank()
                || contrasenaTemporal == null || contrasenaTemporal.isBlank()) {
            return "redirect:/clientes";
        }
        return "confirmacion-cliente";
    }

    private void prepararCatalogos(Model model) {
        model.addAttribute("entrenadores", membresiaService.listarEntrenadores());
        model.addAttribute("tiposCatalogo", membresiaService.listarTiposActivos());
        model.addAttribute("tiposMembresia", Arrays.asList(TipoMembresia.values()));
        model.addAttribute("fechaHoy", LocalDate.now().toString());
    }

    private int determinarPaso(BindingResult resultado) {
        if (resultado.hasFieldErrors("tipoCatalogoId")
                || resultado.hasFieldErrors("fechaInicio")
                || resultado.hasFieldErrors("entrenadorId")) {
            return 2;
        }
        if (resultado.hasFieldErrors("contrasenaTemporal")) {
            return 3;
        }
        return 1;
    }

    private boolean contiene(String valor, String termino) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(termino);
    }
}
