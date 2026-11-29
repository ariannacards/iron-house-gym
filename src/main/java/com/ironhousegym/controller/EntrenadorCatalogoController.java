package com.ironhousegym.controller;
import com.ironhousegym.dto.*;
import com.ironhousegym.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller @PreAuthorize("hasRole('ENTRENADOR')")
public class EntrenadorCatalogoController {
 private final CatalogoEjercicioService catalogo;private final EvaluacionClienteService evaluaciones;private final EntrenamientoService entrenamiento;
 public EntrenadorCatalogoController(CatalogoEjercicioService catalogo,EvaluacionClienteService evaluaciones,EntrenamientoService entrenamiento){this.catalogo=catalogo;this.evaluaciones=evaluaciones;this.entrenamiento=entrenamiento;}
 @GetMapping("/ejercicios-catalogo")
 public String buscar(@RequestParam(defaultValue="")String buscar,Authentication auth,Model model){model.addAttribute("ejercicios",catalogo.buscar(buscar,auth.getName()));model.addAttribute("buscar",buscar);return "catalogo-ejercicios";}
 @GetMapping("/ejercicios-catalogo/nuevo")
 public String nuevo(Model model){model.addAttribute("edicionCatalogo",false);if(!model.containsAttribute("ejercicioCatalogo"))model.addAttribute("ejercicioCatalogo",new CatalogoEjercicioForm());return "ejercicio-catalogo-form";}
 @PostMapping("/ejercicios-catalogo/nuevo")
 public String registrar(@ModelAttribute("ejercicioCatalogo")CatalogoEjercicioForm f,Authentication auth,Model model,RedirectAttributes flash){try{catalogo.registrar(f,auth.getName());flash.addFlashAttribute("mensajeExito","Ejercicio registrado en el catálogo compartido.");return "redirect:/ejercicios-catalogo";}catch(IllegalArgumentException e){model.addAttribute("error",e.getMessage());return nuevo(model);}}
 @GetMapping("/ejercicios-catalogo/{id}/editar")
 public String editarEjercicio(@PathVariable Long id,Authentication auth,Model model){
  if(!model.containsAttribute("ejercicioCatalogo"))model.addAttribute("ejercicioCatalogo",catalogo.formulario(id,auth.getName()));
  model.addAttribute("edicionCatalogo",true);model.addAttribute("idCatalogo",id);return "ejercicio-catalogo-form";
 }
 @PostMapping("/ejercicios-catalogo/{id}/editar")
 public String actualizarEjercicio(@PathVariable Long id,@ModelAttribute("ejercicioCatalogo")CatalogoEjercicioForm form,Authentication auth,Model model,RedirectAttributes flash){
  try{catalogo.actualizar(id,form,auth.getName());flash.addFlashAttribute("mensajeExito","Ejercicio actualizado; las rutinas publicadas conservan sus indicaciones anteriores.");return "redirect:/ejercicios-catalogo";}
  catch(IllegalArgumentException ex){model.addAttribute("error",ex.getMessage());return editarEjercicio(id,auth,model);}
 }
 @GetMapping("/planificacion/{clienteId}/evaluacion")
 public String evaluacion(@PathVariable Long clienteId,@RequestParam(required=false)Long evaluacionId,Authentication auth,Model model){
  var actor=entrenamiento.actor(auth.getName(),com.ironhousegym.entity.Rol.ENTRENADOR);
  model.addAttribute("cliente",ClienteAsignadoResumen.de(entrenamiento.clienteAsignado(actor,clienteId)));
  model.addAttribute("evaluaciones",evaluaciones.listar(clienteId,auth.getName()));
  if(!model.containsAttribute("evaluacionForm")){var f=new EvaluacionForm();if(evaluacionId!=null){var e=evaluaciones.autorizada(evaluacionId,clienteId,actor);f.setId(e.getId());f.setObjetivos(e.getObjetivos());f.setExperiencia(e.getExperiencia());f.setObservaciones(e.getObservaciones());}model.addAttribute("evaluacionForm",f);}return "evaluacion-cliente";
 }
 @PostMapping("/planificacion/{clienteId}/evaluacion")
 public String guardarEvaluacion(@PathVariable Long clienteId,@ModelAttribute("evaluacionForm")EvaluacionForm f,BindingResult errores,Authentication auth,Model model,RedirectAttributes flash){
  try{if(errores.hasErrors())throw new IllegalArgumentException("El identificador de evaluación no es válido.");evaluaciones.guardar(clienteId,f,auth.getName());flash.addFlashAttribute("mensajeExito","Evaluación guardada. Las versiones anteriores se conservan.");return "redirect:/planificacion/"+clienteId;}
  catch(IllegalArgumentException e){model.addAttribute("error",e.getMessage());return evaluacion(clienteId,null,auth,model);}
 }
}
