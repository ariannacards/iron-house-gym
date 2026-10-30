package com.ironhousegym.controller;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.TipoMembresiaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Locale;
@Controller
public class ModulosController{
 private final TipoMembresiaCatalogoRepository tipos;private final TipoMembresiaService servicio;
 private final UsuarioRepository usuarios;private final MembresiaRepository membresias;private final MovimientoRepository movimientos;
 public ModulosController(TipoMembresiaCatalogoRepository t,TipoMembresiaService s,UsuarioRepository u,MembresiaRepository m,MovimientoRepository a){
 tipos=t;servicio=s;usuarios=u;membresias=m;movimientos=a;}
 @GetMapping("/tipos-membresia") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String tipos(@RequestParam(defaultValue="")String buscar,Model model){
 String termino=buscar.trim().toLowerCase(Locale.ROOT);
 model.addAttribute("tipos",tipos.findAllByOrderByIdAsc().stream().filter(t->t.getNombre().toLowerCase(Locale.ROOT).contains(termino)).toList());
 model.addAttribute("buscar",buscar);return "tipos-membresia";}
 @GetMapping("/tipos-membresia/nuevo") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String nuevo(Model model){var t=new TipoMembresiaCatalogo();t.setActivo(true);model.addAttribute("tipo",t);return "tipo-membresia-form";}
 @GetMapping("/tipos-membresia/{id}/editar") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String editar(@PathVariable Long id,Model model){model.addAttribute("tipo",tipos.findById(id).orElseThrow(()->noEncontrado()));return "tipo-membresia-form";}
 @PostMapping("/tipos-membresia/guardar") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String guardar(@ModelAttribute("tipo")TipoMembresiaCatalogo tipo,BindingResult resultado,Model model,RedirectAttributes flash){
 if(resultado.hasErrors()){model.addAttribute("error","Revisa los valores del precio y la duración.");return "tipo-membresia-form";}
 try{servicio.guardar(tipo);flash.addFlashAttribute("mensajeExito","Tipo de membresía guardado.");return "redirect:/tipos-membresia";}
 catch(IllegalArgumentException ex){model.addAttribute("error",ex.getMessage());return "tipo-membresia-form";}}
 @PostMapping("/tipos-membresia/{id}/estado") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String estado(@PathVariable Long id,@RequestParam boolean activo,RedirectAttributes flash){
 try{servicio.cambiarEstado(id,activo);flash.addFlashAttribute("mensajeExito",activo?"Tipo activado.":"Tipo desactivado. Las membresías registradas se conservan.");}
 catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}return "redirect:/tipos-membresia";}
 @GetMapping("/clientes/{id}") @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
 public String cliente(@PathVariable Long id,Model model){
 var c=usuarios.findById(id).filter(u->u.getRol()==Rol.CLIENTE).orElseThrow(()->noEncontrado());
 model.addAttribute("cliente",c);model.addAttribute("membresias",membresias.findAllByOrderByIdDesc().stream().filter(m->m.getCliente().getId().equals(id)).toList());return "detalle-cliente";}
 @GetMapping("/membresias/{id}") @PreAuthorize("hasAnyRole('ADMINISTRADOR','RECEPCION')")
 public String membresia(@PathVariable Long id,Model model){model.addAttribute("membresia",membresias.buscarConDetalles(id).orElseThrow(()->noEncontrado()));return "detalle-membresia";}
 @GetMapping("/perfil") public String perfil(Authentication auth,Model model){model.addAttribute("usuario",usuarios.findByCorreo(auth.getName()).orElseThrow(()->noEncontrado()));return "perfil";}
 @GetMapping("/movimientos") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String movimientos(@RequestParam(defaultValue="")String buscar,Model model){
 String termino=buscar.trim().toLowerCase(Locale.ROOT);
 model.addAttribute("movimientos",movimientos.findTop100ByOrderByIdDesc().stream().filter(m->(m.getActor()+" "+m.getAccion()+" "+m.getDetalle()).toLowerCase(Locale.ROOT).contains(termino)).toList());
 model.addAttribute("buscar",buscar);return "movimientos";}
 @GetMapping("/movimientos/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')")
 public String movimiento(@PathVariable Long id,Model model){model.addAttribute("movimiento",movimientos.findById(id).orElseThrow(()->noEncontrado()));return "detalle-movimiento";}
 private ResponseStatusException noEncontrado(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"No se encontró el registro.");}
}
