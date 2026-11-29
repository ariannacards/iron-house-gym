package com.ironhousegym.controller;
import com.ironhousegym.dto.ClienteEdicionDTO;
import com.ironhousegym.service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.validation.*;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller
public class ClienteAdministracionController {
 private final ClienteAdministrativoService clientes;private final MembresiaService membresias;
 public ClienteAdministracionController(ClienteAdministrativoService clientes,MembresiaService membresias){this.clientes=clientes;this.membresias=membresias;}
 @InitBinder("clienteEdicion") void camposPermitidos(WebDataBinder binder){binder.setAllowedFields("nombre","documento","correo","fechaNacimiento","celular");}
 @GetMapping("/clientes/{id}/editar") @PreAuthorize("hasRole('RECEPCION')")
 public String editar(@PathVariable Long id,Model model){
  var c=clientes.consultar(id);var d=new ClienteEdicionDTO();d.setNombre(c.getNombre());d.setDocumento(c.getDocumento());d.setCorreo(c.getCorreo());d.setFechaNacimiento(c.getFechaNacimiento());d.setCelular(c.getCelular());
  model.addAttribute("fechaHoy",com.ironhousegym.domain.FechaInicioMembresia.hoy().toString());model.addAttribute("clienteEdicion",d);model.addAttribute("cliente",c);return "editar-cliente";
 }
 @PostMapping("/clientes/{id}/editar") @PreAuthorize("hasRole('RECEPCION')")
 public String guardar(@PathVariable Long id,@Valid @ModelAttribute("clienteEdicion")ClienteEdicionDTO datos,BindingResult errores,Authentication auth,Model model,RedirectAttributes flash,jakarta.servlet.http.HttpServletResponse response, jakarta.servlet.http.HttpServletRequest request){
  model.addAttribute("fechaHoy",com.ironhousegym.domain.FechaInicioMembresia.hoy().toString());model.addAttribute("cliente",clientes.consultar(id));
  if(request.getParameterMap().keySet().stream().anyMatch(f->!java.util.Set.of("nombre","documento","correo","fechaNacimiento","celular","_csrf").contains(f))){response.setStatus(400);model.addAttribute("error","Solo puedes modificar nombre, documento, correo, fecha de nacimiento y celular desde este formulario.");return "editar-cliente";}
  if(errores.hasErrors())return "editar-cliente";
  try{clientes.editar(id,datos,auth.getName());flash.addFlashAttribute("mensajeExito","Datos administrativos actualizados. Si cambió el correo, el cliente debe volver a iniciar sesión con el nuevo correo.");return "redirect:/clientes/"+id;}
  catch(IllegalArgumentException e){model.addAttribute("error",e.getMessage());return "editar-cliente";}
 }
 @GetMapping("/clientes/{id}/entrenador") @PreAuthorize("hasRole('RECEPCION')")
 public String asignacion(@PathVariable Long id,Model model){
  model.addAttribute("fechaHoy",com.ironhousegym.domain.FechaInicioMembresia.hoy().toString());model.addAttribute("cliente",clientes.consultar(id));model.addAttribute("entrenadores",membresias.listarEntrenadores());
  var actuales=membresias.listarMembresias().stream().filter(m->m.getCliente().getId().equals(id)&&m.getEstado()==com.ironhousegym.entity.EstadoMembresia.VIGENTE).toList();
  model.addAttribute("asignacionesActuales",actuales);
  model.addAttribute("asignacionInicial",membresias.entrenadorActual(id).isEmpty());
  model.addAttribute("entrenadorActualNombre",membresias.entrenadorActual(id).map(com.ironhousegym.entity.Usuario::getNombre).orElse("Sin entrenador asignado"));
  var actualId=membresias.entrenadorActual(id).map(com.ironhousegym.entity.Usuario::getId).orElse(null);
  var alternativas=membresias.listarEntrenadores().stream().filter(e->!java.util.Objects.equals(e.getId(),actualId)).toList();
  model.addAttribute("entrenadores",alternativas);model.addAttribute("sinAlternativas",alternativas.isEmpty());
  return "asignar-entrenador";
 }
 @PostMapping("/clientes/{id}/entrenador") @PreAuthorize("hasRole('RECEPCION')")
 public String asignar(@PathVariable Long id,@RequestParam(required=false)Long entrenadorId,Authentication auth,Model model,RedirectAttributes flash){
  try{membresias.reasignarEntrenador(id,entrenadorId,auth.getName());flash.addFlashAttribute("mensajeExito","Entrenador actualizado en las membresías vigentes del cliente.");return "redirect:/clientes/"+id;}
  catch(IllegalArgumentException e){model.addAttribute("error",e.getMessage());return asignacion(id,model);}
 }
 @PostMapping("/clientes/{id}/asignar-entrenador") @PreAuthorize("hasRole('RECEPCION')")
 public String asignarInicial(@PathVariable Long id,@RequestParam(required=false)Long entrenadorId,Authentication auth,Model model,RedirectAttributes flash){
  try{membresias.asignarEntrenador(id,entrenadorId,auth.getName());flash.addFlashAttribute("mensajeExito","Entrenador asignado.");return "redirect:/clientes/"+id;}
  catch(IllegalArgumentException ex){model.addAttribute("error",ex.getMessage());return asignacion(id,model);}
 }

}
