package com.ironhousegym.controller;

import com.ironhousegym.entity.Rol;
import com.ironhousegym.repository.MembresiaRepository;
import com.ironhousegym.repository.MovimientoRepository;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.AuditoriaConsultaService;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ModulosController {
    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final MovimientoRepository movimientos;
    private final AuditoriaConsultaService auditoria;

    public ModulosController(UsuarioRepository usuarios, MembresiaRepository membresias,
            MovimientoRepository movimientos, AuditoriaConsultaService auditoria) {
        this.usuarios = usuarios;
        this.membresias = membresias;
        this.movimientos = movimientos;
        this.auditoria = auditoria;
    }

    @GetMapping("/clientes/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
    public String cliente(@PathVariable Long id, Model model) {
        var cliente = usuarios.findById(id).filter(u -> u.getRol() == Rol.CLIENTE)
                .orElseThrow(() -> noEncontrado());
        model.addAttribute("cliente", cliente);
        model.addAttribute("membresias", membresias.findAllByOrderByIdDesc().stream()
                .filter(m -> m.getCliente().getId().equals(id)).toList());
        return "detalle-cliente";
    }

    @GetMapping("/membresias/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
    public String membresia(@PathVariable Long id, Model model) {
        model.addAttribute("membresia", membresias.buscarConDetalles(id)
                .orElseThrow(() -> noEncontrado()));
        return "detalle-membresia";
    }

    @GetMapping("/perfil")
    public String perfil(Authentication auth, Model model) {
        model.addAttribute("usuario", usuarios.findByCorreo(auth.getName())
                .orElseThrow(() -> noEncontrado()));
        return "perfil";
    }

    @GetMapping("/movimientos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String movimientos(@RequestParam(defaultValue = "") String buscar,
            @RequestParam(required = false) LocalDate desde,
            @RequestParam(required = false) LocalDate hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano,
            @RequestParam(required = false) Long hastaId,
            @RequestParam(defaultValue="operativas") String ambito,@RequestParam(defaultValue="") String operacion,Model model) {
        // Los enlaces antiguos tampoco reabren la vista técnica en esta pantalla.
        ambito = "administrativas";
        var consulta = auditoria.consultar(buscar, desde, hasta, pagina, tamano, hastaId,ambito,operacion);
        var resultados = consulta.pagina();
        model.addAttribute("movimientos", resultados.getContent());
        model.addAttribute("paginaMovimientos", resultados);
        model.addAttribute("buscar", buscar);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("tamano", tamano);
        model.addAttribute("hastaId", consulta.hastaId());
        model.addAttribute("ambito",ambito);model.addAttribute("operacion",operacion);model.addAttribute("etiquetasAccion",auditoria.etiquetas());
        return "movimientos";
    }

    @GetMapping("/movimientos/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public String movimiento(@PathVariable Long id, Model model) {
        model.addAttribute("etiquetasAccion",auditoria.etiquetas());
        model.addAttribute("movimiento", movimientos.findById(id)
                .filter(m -> auditoria.esAdministrativa(m.getAccion()))
                .orElseThrow(() -> noEncontrado()));
        return "detalle-movimiento";
    }

    private ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el registro.");
    }
}
