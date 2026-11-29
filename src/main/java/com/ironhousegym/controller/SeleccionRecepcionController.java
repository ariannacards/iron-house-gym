package com.ironhousegym.controller;

import com.ironhousegym.service.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** DTO de selección: nunca serializa usuarios, credenciales ni entidades completas. */
@RestController
@RequestMapping("/recepcion/seleccion")
@PreAuthorize("hasRole('RECEPCION')")
public class SeleccionRecepcionController {
    private final ConsultaListadosService consultas;
    private final MembresiaService membresias;
    private final SolicitudBajaService bajas;
    public SeleccionRecepcionController(ConsultaListadosService c,MembresiaService m,SolicitudBajaService b) {
        consultas=c;membresias=m;bajas=b;
    }
    public record Cliente(Long id,String nombre,String codigo,String documento) { }
    public record Clientes(List<Cliente> items,int pagina,int totalPaginas,long total) { }
    public record Membresia(Long id,String etiqueta) { }
    @GetMapping("/clientes")
    public Clientes clientes(@RequestParam(defaultValue="")String buscar,@RequestParam(defaultValue="0")int pagina) {
        try {
            var p=consultas.clientes(buscar,"ACTIVO",pagina,10);
            return new Clientes(p.getContent().stream().map(u->new Cliente(u.getId(),u.getNombre(),u.getCodigo(),u.getDocumento())).toList(),p.getNumber(),p.getTotalPages(),p.getTotalElements());
        } catch(IllegalArgumentException ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,ex.getMessage());}
    }
    @GetMapping("/clientes/{id}/membresias")
    public List<Membresia> membresias(@PathVariable Long id) {
        return bajas.vigentesDelCliente(id).stream().map(m->new Membresia(m.getId(),m.getNombrePlan()+" · "+m.getCodigo()+" · vence "+m.getFechaVencimiento().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))).toList();
    }
    @GetMapping("/resumen")
    public MembresiaService.ResumenRegistro resumen(@RequestParam Long clienteId,@RequestParam Long tipoId,@RequestParam Long entrenadorId,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate fechaInicio) {
        try {return membresias.previsualizar(clienteId,tipoId,entrenadorId,fechaInicio);}
        catch(IllegalArgumentException ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,ex.getMessage());}
    }
}
