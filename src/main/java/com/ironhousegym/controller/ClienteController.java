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
    private final com.ironhousegym.service.ConsultaListadosService consultas;

    private final UsuarioRepository usuarioRepository;
    private final com.ironhousegym.service.MovimientoService movimientos;
    private final MembresiaService membresiaService;
    private final RegistroClienteCompletoService registroClienteService;

    public ClienteController(
            UsuarioRepository usuarioRepository,
            MembresiaService membresiaService,
            RegistroClienteCompletoService registroClienteService, com.ironhousegym.service.MovimientoService movimientos, com.ironhousegym.service.ConsultaListadosService consultas) {
        this.consultas=consultas;
        this.movimientos = movimientos;
        this.usuarioRepository = usuarioRepository;
        this.membresiaService = membresiaService;
        this.registroClienteService = registroClienteService;
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
    public String listarClientes(@RequestParam(required=false) String buscar,
            @RequestParam(required=false) String estadoFiltro,@RequestParam(defaultValue="0") int pagina,
            @RequestParam(defaultValue="20") int tamano,Model model,jakarta.servlet.http.HttpServletRequest request) {
        var resultados=consultas.clientes(buscar,estadoFiltro,pagina,tamano);
        model.addAttribute("clientes",resultados.getContent());model.addAttribute("buscar",buscar==null?"":buscar);
        model.addAttribute("estadoFiltro",estadoFiltro==null?"TODOS":estadoFiltro);model.addAttribute("cantidadClientes",resultados.getTotalElements());
        PaginacionModelo.preparar(model,resultados,"/clientes",request);return "clientes";
    }

    @GetMapping("/clientes/nuevo")
    @PreAuthorize("hasRole('RECEPCION')")
    public String mostrarFormulario(Model model) {
        RegistroClienteWizardDTO dto = new RegistroClienteWizardDTO();
        dto.setFechaInicio(com.ironhousegym.domain.FechaInicioMembresia.hoy());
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
            RedirectAttributes redirectAttributes, org.springframework.security.core.Authentication auth) {

        if (resultado.hasFieldErrors("nombre") || resultado.hasFieldErrors("documento")
                || resultado.hasFieldErrors("correo") || resultado.hasFieldErrors("fechaNacimiento")
                || resultado.hasFieldErrors("celular")) {
            prepararCatalogos(model);
            model.addAttribute("pasoInicial", 1);
            return "registrar-cliente";
        }
        if (resultado.hasErrors()) {
            prepararCatalogos(model);
            model.addAttribute("pasoInicial", determinarPaso(resultado));
            return "registrar-cliente";
        }

        try {
            RegistroClienteCompletoResultado registro = registroClienteService.registrar(datos,auth.getName());
            redirectAttributes.addFlashAttribute("clienteCodigo", registro.clienteCodigo());
            redirectAttributes.addFlashAttribute("clienteNombre", registro.clienteNombre());
            redirectAttributes.addFlashAttribute("clienteCorreo", registro.clienteCorreo());
            redirectAttributes.addFlashAttribute("clienteNacimiento", datos.getFechaNacimiento());
            redirectAttributes.addFlashAttribute("clienteEdad", com.ironhousegym.domain.DatosPersonalesCliente.edad(datos.getFechaNacimiento()));
            redirectAttributes.addFlashAttribute("clienteCelular", datos.getCelular());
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
    public String confirmarRegistro(jakarta.servlet.http.HttpServletRequest request,
                                   jakarta.servlet.http.HttpServletResponse response) {
        var flash=org.springframework.web.servlet.support.RequestContextUtils.getInputFlashMap(request);
        response.setHeader("Cache-Control","no-store");
        if(flash==null || !flash.containsKey("clienteCodigo") || !flash.containsKey("contrasenaTemporal"))return "redirect:/clientes";
        return "confirmacion-cliente";
    }

    private void prepararCatalogos(Model model) {
        model.addAttribute("entrenadores", membresiaService.listarEntrenadores());
        model.addAttribute("tiposCatalogo", membresiaService.listarTiposActivos());
        model.addAttribute("tiposMembresia", Arrays.asList(TipoMembresia.values()));
        model.addAttribute("fechaHoy", com.ironhousegym.domain.FechaInicioMembresia.hoy().toString());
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
