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
 private final com.ironhousegym.service.ConsultaMembresiaClienteService consultaMembresia;
 @InitBinder("sesionForm")
 public void prepararSeries(org.springframework.web.bind.WebDataBinder binder,jakarta.servlet.http.HttpServletRequest request){
  binder.setAutoGrowCollectionLimit(com.ironhousegym.validation.IndicesSeries.limite(request.getParameterMap().keySet()));
  binder.setAllowedFields("id","fecha","observaciones","resultados","finalizar","sesionPlanId","tokenRegistro","seriesJson","series[*].ejercicioId","series[*].numero","series[*].repeticiones","series[*].peso","series[*].observaciones");

 }
 private final EntrenamientoService servicio;
 private final com.ironhousegym.service.BitacoraClienteService bitacora;
 private final com.ironhousegym.service.SeriesFormularioService seriesFormulario;
 private final com.ironhousegym.service.EvaluacionClienteService evaluaciones;
 private final com.ironhousegym.service.CatalogoEjercicioService catalogo;
 public EntrenamientoController(EntrenamientoService s,com.ironhousegym.service.EvaluacionClienteService evaluaciones,com.ironhousegym.service.CatalogoEjercicioService catalogo,com.ironhousegym.service.BitacoraClienteService bitacora,com.ironhousegym.service.SeriesFormularioService seriesFormulario,com.ironhousegym.service.ConsultaMembresiaClienteService consultaMembresia){servicio=s;this.evaluaciones=evaluaciones;this.catalogo=catalogo;this.bitacora=bitacora;this.seriesFormulario=seriesFormulario;this.consultaMembresia=consultaMembresia;}
 private Usuario entrenador(Authentication a){return servicio.actor(a.getName(),Rol.ENTRENADOR);}
 private Usuario cliente(Authentication a){return servicio.actor(a.getName(),Rol.CLIENTE);}
 @GetMapping("/mis-clientes") @PreAuthorize("hasRole('ENTRENADOR')")
 public String clientes(Authentication a,Model m){
  var asignadas=servicio.clientesAsignados(entrenador(a));
  var objetivos=new java.util.HashMap<Long,String>();
  for(var miembro:asignadas)objetivos.put(miembro.getId(),evaluaciones.objetivosActuales(miembro.getId(),a.getName()));
  m.addAttribute("objetivosAsignados",objetivos);
  m.addAttribute("clientes",asignadas.stream().map(ClienteAsignadoResumen::de).toList());return "entrenador-clientes";
 }
 @GetMapping("/planificacion/{clienteId}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String plan(@PathVariable Long clienteId,@RequestParam(required=false)Long rutinaId,Authentication a,Model m){
  var e=entrenador(a);m.addAttribute("cliente",ClienteAsignadoResumen.de(servicio.clienteAsignado(e,clienteId)));
  m.addAttribute("rutinaActualId",servicio.rutinaActualId(servicio.clienteAsignado(e,clienteId)));
  m.addAttribute("objetivoCliente",evaluaciones.objetivosActuales(clienteId,a.getName()));
  m.addAttribute("evaluaciones",evaluaciones.listar(clienteId,a.getName()));m.addAttribute("catalogoEjercicios",catalogo.buscar("",a.getName()));m.addAttribute("programas",ProgramaBExperience.values());
  if(rutinaId!=null){
   var r=servicio.rutinaEntrenador(e,rutinaId);
   if(!r.getCliente().getId().equals(clienteId))throw new org.springframework.security.access.AccessDeniedException("Cliente no válido.");
   if(!"BORRADOR".equals(r.getEstado()))return "redirect:/rutinas";
   return "redirect:/planificacion/"+clienteId+"/asistente?rutinaId="+r.getId();
  }else if(!m.containsAttribute("rutinaForm"))m.addAttribute("rutinaForm",new RutinaForm());
  var visibles=servicio.rutinasEntrenador(e).stream().filter(r->r.getCliente().getId().equals(clienteId)).toList();m.addAttribute("rutinas",visibles);m.addAttribute("versionesRutinas",servicio.versionesRutinas(visibles));return "planificacion";
 }
 @PostMapping("/planificacion/{clienteId}/rutinas") @PreAuthorize("hasRole('ENTRENADOR')")
 public String guardar(@PathVariable Long clienteId,@ModelAttribute("rutinaForm")RutinaForm f,BindingResult validacion,Authentication a,Model m,RedirectAttributes flash){
  try{if(validacion.hasErrors())throw new IllegalArgumentException("Revisa los identificadores, series, repeticiones y descansos: deben ser números enteros.");servicio.guardarRutina(entrenador(a),clienteId,f);flash.addFlashAttribute("mensajeExito","Rutina guardada correctamente.");return "redirect:/rutinas";}
  catch(IllegalArgumentException ex){m.addAttribute("error",ex.getMessage());m.addAttribute("rutinaForm",f);return plan(clienteId,null,a,m);}
 }
 @GetMapping("/rutinas") @PreAuthorize("hasRole('ENTRENADOR')")
 public String rutinas(Authentication a,Model m){var actor=entrenador(a);var visibles=servicio.rutinasEntrenador(actor);m.addAttribute("rutinas",visibles);m.addAttribute("versionesRutinas",servicio.versionesRutinas(visibles));var actuales=new java.util.HashMap<Long,Long>();for(var c:servicio.clientesAsignados(actor)){var id=servicio.rutinaActualId(c);if(id!=null)actuales.put(c.getId(),id);}m.addAttribute("actualesPorCliente",actuales);return "rutinas";}
 @GetMapping("/rutinas/{id}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String detalleEntrenador(@PathVariable Long id,Authentication a,Model m){
  var rutina=servicio.rutinaEntrenador(entrenador(a),id);m.addAttribute("rutina",rutina);m.addAttribute("versionesRutinas",servicio.versionesRutinas(java.util.List.of(rutina)));m.addAttribute("rutinaActual",java.util.Objects.equals(id,servicio.rutinaActualId(rutina.getCliente())));m.addAttribute("ejercicios",servicio.ejercicios(id));m.addAttribute("sesionesPlan",servicio.sesionesPlan(id));return "entrenador-rutina";
 }
 @PostMapping("/rutinas/{id}/publicar") @PreAuthorize("hasRole('ENTRENADOR')")
 public String publicar(@PathVariable Long id,@RequestParam(defaultValue="false")boolean confirmar,Authentication a,RedirectAttributes flash){
  try{if(!confirmar)throw new IllegalArgumentException("Confirma la publicación de la rutina.");servicio.publicar(entrenador(a),id);flash.addFlashAttribute("mensajeExito","Rutina publicada para el cliente.");}
  catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}return "redirect:/rutinas";
 }
 @GetMapping("/seguimiento") @PreAuthorize("hasRole('ENTRENADOR')")
 public String seguimiento(Authentication a,Model m){m.addAttribute("retornoConsulta","/seguimiento");m.addAttribute("sesiones",servicio.seguimiento(entrenador(a)));return "seguimiento";}
 @GetMapping("/seguimiento/{id}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String seguimientoDetalle(@PathVariable Long id,@RequestParam(required=false)String volver,Authentication a,Model m){
  m.addAttribute("volverListado",RetornoConsulta.seguro(volver,"/seguimiento"));
  m.addAttribute("sesion",servicio.sesionEntrenador(entrenador(a),id));m.addAttribute("seriesReales",bitacora.detalle(servicio.sesionEntrenador(entrenador(a),id)));m.addAttribute("entrenador",true);m.addAttribute("puedeComentar",servicio.sesionEntrenador(entrenador(a),id).getRutina().getEntrenador().getId().equals(entrenador(a).getId()));return "sesion-detalle";
 }
 @PostMapping("/seguimiento/{id}/comentario") @PreAuthorize("hasRole('ENTRENADOR')")
 public String comentar(@PathVariable Long id,@RequestParam String comentario,Authentication a,RedirectAttributes flash){
  try{servicio.comentar(entrenador(a),id,comentario);flash.addFlashAttribute("mensajeExito","Seguimiento guardado.");}
  catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}return "redirect:/seguimiento/"+id;
 }
 @PostMapping("/rutinas/{id}/nueva-version") @PreAuthorize("hasRole('ENTRENADOR')")
 public String nuevaVersion(@PathVariable Long id,Authentication a,RedirectAttributes flash){
  try{var copia=servicio.nuevaVersion(entrenador(a),id);flash.addFlashAttribute("mensajeExito","Borrador disponible. La rutina actual se conserva.");return "redirect:/planificacion/"+copia.getCliente().getId()+"/asistente?rutinaId="+copia.getId();}
  catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());return "redirect:/rutinas";}
 }
 @GetMapping("/mis-rutinas") @PreAuthorize("hasRole('CLIENTE')")
 public String misRutinas(Authentication a,Model m){var c=cliente(a);var visibles=servicio.rutinasCliente(c);m.addAttribute("rutinas",visibles);m.addAttribute("versionesRutinas",servicio.versionesRutinas(visibles));m.addAttribute("rutinaActualId",servicio.rutinaActualId(c));return "mis-rutinas";}
 @GetMapping("/mis-rutinas/{id}") @PreAuthorize("hasRole('CLIENTE')")
 public String detalle(@PathVariable Long id,Authentication a,Model m){var rutina=servicio.rutinaCliente(cliente(a),id);m.addAttribute("rutina",rutina);m.addAttribute("versionesRutinas",servicio.versionesRutinas(java.util.List.of(rutina)));m.addAttribute("ejercicios",servicio.ejercicios(id));m.addAttribute("sesionesPlan",servicio.sesionesPlan(id));m.addAttribute("rutinaActual",java.util.Objects.equals(id,servicio.rutinaActualId(cliente(a))));return "rutina-detalle";}
 @PostMapping("/mis-rutinas/{rutinaId}/iniciar") @PreAuthorize("hasRole('CLIENTE')")
 public String iniciar(@PathVariable Long rutinaId,@RequestParam Long sesionPlanId,Authentication a,RedirectAttributes flash){
  try{
   var sesion=bitacora.iniciar(cliente(a),rutinaId,sesionPlanId);
   flash.addFlashAttribute("mensajeExito","Borrador disponible. Registra los resultados que realmente realizaste.");
   return "redirect:/mi-historial/"+sesion.getId()+"/editar";
  }catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());return "redirect:/mis-rutinas/"+rutinaId;}
 }
 @GetMapping("/mis-rutinas/{rutinaId}/registrar") @PreAuthorize("hasRole('CLIENTE')")
 public String formularioSesion(@PathVariable("rutinaId") Long id,@RequestParam(required=false)Long sesionId,@RequestParam(required=false)Long sesionPlanId,Authentication a,Model m){
  var c=cliente(a);m.addAttribute("rutina",servicio.rutinaCliente(c,id));m.addAttribute("planesDisponibles",bitacora.planes(c,id));m.addAttribute("hoyEntrenamiento",com.ironhousegym.service.BitacoraClienteService.hoy());
  if(!m.containsAttribute("sesionForm")){
   try{m.addAttribute("sesionForm",sesionId==null?bitacora.nuevo(c,id,sesionPlanId):bitacora.formulario(c,sesionId));}
   catch(IllegalArgumentException ex){m.addAttribute("error",ex.getMessage());m.addAttribute("registroNoDisponible",true);m.addAttribute("sesionForm",new SesionForm());}
  }
  var f=(SesionForm)m.getAttribute("sesionForm");
  m.addAttribute("ejercicios",f.getSesionPlanId()==null?java.util.List.of():bitacora.ejercicios(c,id,f.getSesionPlanId()));
  return "entrenamiento-form";
 }
 @PostMapping("/mis-rutinas/{rutinaId}/registrar") @PreAuthorize("hasRole('CLIENTE')")
 public String registrar(@PathVariable("rutinaId") Long id,@ModelAttribute("sesionForm")SesionForm f,BindingResult validacion,Authentication a,Model m,RedirectAttributes flash){
  try{if(validacion.hasErrors())return formularioSesion(id,null,null,a,m);seriesFormulario.cargar(f);servicio.guardarSesion(cliente(a),id,f);flash.addFlashAttribute("mensajeExito","Entrenamiento guardado.");return "redirect:/mi-historial";}
  catch(com.ironhousegym.validation.SeriesRealesInvalidasException ex){
   ex.getErrores().forEach((campo,mensaje)->{if(!validacion.hasFieldErrors(campo))validacion.rejectValue(campo,"resultado.invalido",mensaje);});
   return formularioSesion(id,null,null,a,m);
  }
  catch(IllegalArgumentException ex){m.addAttribute("error",ex.getMessage());return formularioSesion(id,null,null,a,m);}
 }
 @GetMapping({"/mi-historial","/mi-bitacora"}) @PreAuthorize("hasRole('CLIENTE')")
 public String historial(Authentication a,Model m,
   @RequestParam(required=false)@org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)java.time.LocalDate desde,
   @RequestParam(required=false)@org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE)java.time.LocalDate hasta,
   @RequestParam(defaultValue="")String estado,@RequestParam(defaultValue="0")int pagina,@RequestParam(defaultValue="20")int tamano,
   jakarta.servlet.http.HttpServletRequest request){
  var c=cliente(a);
  org.springframework.data.domain.Page<SesionEntrenamiento> resultados;
  try {resultados=servicio.historialFiltrado(c,desde,hasta,estado,pagina,tamano);}
  catch(IllegalArgumentException ex){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,ex.getMessage());}
  var registros=resultados.getContent();m.addAttribute("sesiones",registros);
  var editables=new java.util.HashMap<Long,Boolean>();
  for(var registro:registros)editables.put(registro.getId(),"BORRADOR".equals(registro.getEstado())&&bitacora.motivoNoEditable(c,registro.getId())==null);
  m.addAttribute("puedeContinuarSesiones",editables);m.addAttribute("rutinaActualId",servicio.rutinaActualId(c));
  m.addAttribute("desde",desde);m.addAttribute("hasta",hasta);m.addAttribute("estado",estado);m.addAttribute("tamano",tamano);
  PaginacionModelo.preparar(m,resultados,"/mi-historial",request);m.addAttribute("retornoConsulta",PaginacionModelo.actual("/mi-historial",request,pagina));
  return "mi-historial";
 }

 @GetMapping("/mi-historial/{id}") @PreAuthorize("hasRole('CLIENTE')")
 public String sesion(@PathVariable Long id,@RequestParam(required=false)String volver,Authentication a,Model m){m.addAttribute("volverListado",RetornoConsulta.seguro(volver,"/mi-historial"));var c=cliente(a);var registro=servicio.sesionCliente(c,id);m.addAttribute("sesion",registro);m.addAttribute("seriesReales",bitacora.detalle(registro));String motivo=bitacora.motivoNoEditable(c,id);m.addAttribute("puedeContinuar",motivo==null);m.addAttribute("motivoNoEditable",motivo);m.addAttribute("entrenador",false);return "sesion-detalle";}
 @GetMapping("/mi-historial/{id}/editar") @PreAuthorize("hasRole('CLIENTE')")
 public String editar(@PathVariable Long id,Authentication a,Model m,RedirectAttributes flash){
  var c=cliente(a);var registro=servicio.sesionCliente(c,id);
  try {
   m.addAttribute("sesionForm",bitacora.formulario(c,id));
   return formularioSesion(registro.getRutina().getId(),id,null,a,m);
  } catch(IllegalArgumentException ex) {
   flash.addFlashAttribute("error",ex.getMessage());
   return "redirect:/mi-historial/"+id;
  }
 }

 @GetMapping("/mi-membresia") @PreAuthorize("hasRole('CLIENTE')")
 public String miMembresia(Authentication a,Model m){var vista=consultaMembresia.consultar(a.getName());m.addAttribute("membresias",vista.membresias());m.addAttribute("membresiaActualId",vista.actualId());m.addAttribute("estadosMembresia",vista.estados());m.addAttribute("solicitudesCliente",vista.solicitudes());m.addAttribute("periodosInconsistentes",vista.periodosInconsistentes());return "mi-membresia";}
}
