package com.ironhousegym.controller;
import com.ironhousegym.entity.*;
import com.ironhousegym.dto.*;
import com.ironhousegym.service.EntrenamientoService;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.validation.BindingResult;
import java.time.LocalDate;

@Controller
public class EntrenamientoController {
 private final EntrenamientoService servicio;
 public EntrenamientoController(EntrenamientoService s){servicio=s;}
 private Usuario entrenador(Authentication a){return servicio.actor(a.getName(),Rol.ENTRENADOR);}
 private Usuario cliente(Authentication a){return servicio.actor(a.getName(),Rol.CLIENTE);}
 @GetMapping("/mis-clientes") @PreAuthorize("hasRole('ENTRENADOR')")
 public String clientes(Authentication a,Model m){
  var asignadas=servicio.asignaciones(entrenador(a));m.addAttribute("membresias",asignadas);
  m.addAttribute("clientes",asignadas.stream().map(Membresia::getCliente).distinct().toList());return "entrenador-clientes";
 }
 @GetMapping("/planificacion/{clienteId}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String plan(@PathVariable Long clienteId,@RequestParam(required=false)Long rutinaId,Authentication a,Model m){
  var e=entrenador(a);m.addAttribute("cliente",servicio.clienteAsignado(e,clienteId));
  if(rutinaId!=null){
   var r=servicio.rutinaEntrenador(e,rutinaId);
   if(!r.getCliente().getId().equals(clienteId))throw new org.springframework.security.access.AccessDeniedException("Cliente no válido.");
   if(!"BORRADOR".equals(r.getEstado()))return "redirect:/rutinas";
   m.addAttribute("rutinaForm",servicio.formulario(r));
  }else if(!m.containsAttribute("rutinaForm"))m.addAttribute("rutinaForm",new RutinaForm());
  m.addAttribute("rutinas",servicio.rutinasEntrenador(e).stream().filter(r->r.getCliente().getId().equals(clienteId)).toList());return "planificacion";
 }
 @PostMapping("/planificacion/{clienteId}/rutinas") @PreAuthorize("hasRole('ENTRENADOR')")
 public String guardar(@PathVariable Long clienteId,@ModelAttribute("rutinaForm")RutinaForm f,Authentication a,Model m,RedirectAttributes flash){
  try{servicio.guardarRutina(entrenador(a),clienteId,f);flash.addFlashAttribute("mensajeExito","Rutina guardada correctamente.");return "redirect:/rutinas";}
  catch(IllegalArgumentException ex){m.addAttribute("error",ex.getMessage());m.addAttribute("rutinaForm",f);return plan(clienteId,null,a,m);}
 }
 @GetMapping("/rutinas") @PreAuthorize("hasRole('ENTRENADOR')")
 public String rutinas(Authentication a,Model m){m.addAttribute("rutinas",servicio.rutinasEntrenador(entrenador(a)));return "rutinas";}
 @GetMapping("/rutinas/{id}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String detalleEntrenador(@PathVariable Long id,Authentication a,Model m){
  m.addAttribute("rutina",servicio.rutinaEntrenador(entrenador(a),id));m.addAttribute("ejercicios",servicio.ejercicios(id));return "entrenador-rutina";
 }
 @PostMapping("/rutinas/{id}/publicar") @PreAuthorize("hasRole('ENTRENADOR')")
 public String publicar(@PathVariable Long id,Authentication a,RedirectAttributes flash){
  try{servicio.publicar(entrenador(a),id);flash.addFlashAttribute("mensajeExito","Rutina publicada para el cliente.");}
  catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}return "redirect:/rutinas";
 }
 @GetMapping("/seguimiento") @PreAuthorize("hasRole('ENTRENADOR')")
 public String seguimiento(Authentication a,Model m){m.addAttribute("sesiones",servicio.seguimiento(entrenador(a)));return "seguimiento";}
 @GetMapping("/seguimiento/{id}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String seguimientoDetalle(@PathVariable Long id,Authentication a,Model m){
  m.addAttribute("sesion",servicio.sesionEntrenador(entrenador(a),id));m.addAttribute("entrenador",true);return "sesion-detalle";
 }
 @PostMapping("/seguimiento/{id}/comentario") @PreAuthorize("hasRole('ENTRENADOR')")
 public String comentar(@PathVariable Long id,@RequestParam String comentario,Authentication a,RedirectAttributes flash){
  try{servicio.comentar(entrenador(a),id,comentario);flash.addFlashAttribute("mensajeExito","Seguimiento guardado.");}
  catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}return "redirect:/seguimiento/"+id;
 }
 @GetMapping("/mis-rutinas") @PreAuthorize("hasRole('CLIENTE')")
 public String misRutinas(Authentication a,Model m){m.addAttribute("rutinas",servicio.rutinasCliente(cliente(a)));return "mis-rutinas";}
 @GetMapping("/mis-rutinas/{id}") @PreAuthorize("hasRole('CLIENTE')")
 public String detalle(@PathVariable Long id,Authentication a,Model m){m.addAttribute("rutina",servicio.rutinaCliente(cliente(a),id));m.addAttribute("ejercicios",servicio.ejercicios(id));return "rutina-detalle";}
 @GetMapping("/mis-rutinas/{rutinaId}/registrar") @PreAuthorize("hasRole('CLIENTE')")
 public String formularioSesion(@PathVariable("rutinaId") Long id,@RequestParam(required=false)Long sesionId,Authentication a,Model m){
  m.addAttribute("rutina",servicio.rutinaCliente(cliente(a),id));m.addAttribute("ejercicios",servicio.ejercicios(id));
  if(!m.containsAttribute("sesionForm")){
   var f=new SesionForm();f.setFecha(LocalDate.now());f.setFinalizar(false);
   if(sesionId!=null){var s=servicio.sesionCliente(cliente(a),sesionId);if(!s.getRutina().getId().equals(id))throw new org.springframework.security.access.AccessDeniedException("Rutina incorrecta.");f=servicio.formularioSesion(s);}
   m.addAttribute("sesionForm",f);
  }return "entrenamiento-form";
 }
 @PostMapping("/mis-rutinas/{rutinaId}/registrar") @PreAuthorize("hasRole('CLIENTE')")
 public String registrar(@PathVariable("rutinaId") Long id,@ModelAttribute("sesionForm")SesionForm f,BindingResult validacion,Authentication a,Model m,RedirectAttributes flash){
  try{if(validacion.hasErrors())throw new IllegalArgumentException("Revisa la fecha del entrenamiento.");servicio.guardarSesion(cliente(a),id,f);flash.addFlashAttribute("mensajeExito","Entrenamiento guardado.");return "redirect:/mi-historial";}
  catch(IllegalArgumentException ex){m.addAttribute("error",ex.getMessage());return formularioSesion(id,null,a,m);}
 }
 @GetMapping({"/mi-historial","/mi-bitacora"}) @PreAuthorize("hasRole('CLIENTE')")
 public String historial(Authentication a,Model m){m.addAttribute("sesiones",servicio.historial(cliente(a)));return "mi-historial";}
 @GetMapping("/mi-historial/{id}") @PreAuthorize("hasRole('CLIENTE')")
 public String sesion(@PathVariable Long id,Authentication a,Model m){m.addAttribute("sesion",servicio.sesionCliente(cliente(a),id));m.addAttribute("entrenador",false);return "sesion-detalle";}
 @GetMapping("/mi-historial/{id}/editar") @PreAuthorize("hasRole('CLIENTE')")
 public String editar(@PathVariable Long id,Authentication a,Model m){
  var s=servicio.sesionCliente(cliente(a),id);if(!"BORRADOR".equals(s.getEstado()))return "redirect:/mi-historial/"+id;m.addAttribute("sesionForm",servicio.formularioSesion(s));return formularioSesion(s.getRutina().getId(),null,a,m);
 }
 @GetMapping("/mi-membresia") @PreAuthorize("hasRole('CLIENTE')")
 public String miMembresia(Authentication a,Model m){m.addAttribute("membresias",servicio.membresiasCliente(cliente(a)));return "mi-membresia";}
}
