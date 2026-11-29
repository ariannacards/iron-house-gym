package com.ironhousegym.controller;
import com.ironhousegym.entity.*;
import com.ironhousegym.service.*;
import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

@Controller
public class ClienteConsultaController {
 private final EntrenamientoService entrenamiento;private final ResumenClienteService resumen;
 public ClienteConsultaController(EntrenamientoService e,ResumenClienteService r){entrenamiento=e;resumen=r;}
 @GetMapping("/mi-calendario") @PreAuthorize("hasRole('CLIENTE')")
 public String calendario(@RequestParam(required=false)String mes,@RequestParam(required=false)LocalDate fecha,Authentication a,Model m){
  var c=entrenamiento.actor(a.getName(),Rol.CLIENTE);YearMonth periodo;
  try{periodo=mes==null?YearMonth.from(BitacoraClienteService.hoy()):YearMonth.parse(mes);periodo.minusMonths(1);periodo.plusMonths(1);}catch(Exception e){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Indica un mes válido (AAAA-MM).");}
  m.addAttribute("fechaHoy",BitacoraClienteService.hoy());
  m.addAttribute("mesNombre",periodo.format(java.time.format.DateTimeFormatter.ofPattern("MMMM 'de' uuuu",java.util.Locale.forLanguageTag("es-PE"))));m.addAttribute("mes",periodo);m.addAttribute("anterior",periodo.minusMonths(1));m.addAttribute("siguiente",periodo.plusMonths(1));m.addAttribute("dias",resumen.calendario(c,periodo));m.addAttribute("registros",resumen.mes(c,periodo).stream().filter(s->fecha==null||s.getFecha().equals(fecha)).toList());m.addAttribute("fechaSeleccionada",fecha);m.addAttribute("retornoConsulta","/mi-calendario?mes="+periodo+(fecha==null?"":"&fecha="+fecha));return "mi-calendario";
 }
 @GetMapping({"/mi-progreso","/mi-resumen"}) @PreAuthorize("hasRole('CLIENTE')")
 public String progreso(@RequestParam(required=false)LocalDate desde,@RequestParam(required=false)LocalDate hasta,Authentication a,Model m){return mostrar(entrenamiento.actor(a.getName(),Rol.CLIENTE),desde,hasta,false,m);}
 @GetMapping("/seguimiento/progreso/{clienteId}") @PreAuthorize("hasRole('ENTRENADOR')")
 public String progresoEntrenador(@PathVariable Long clienteId,@RequestParam(required=false)LocalDate desde,@RequestParam(required=false)LocalDate hasta,Authentication a,Model m){var c=entrenamiento.clienteAsignado(entrenamiento.actor(a.getName(),Rol.ENTRENADOR),clienteId);return mostrar(c,desde,hasta,true,m);}
 private String mostrar(Usuario c,LocalDate desde,LocalDate hasta,boolean entrenador,Model m){
  if(hasta==null)hasta=BitacoraClienteService.hoy();if(desde==null)desde=hasta.withDayOfMonth(1);
  m.addAttribute("retornoConsulta",entrenador?"/seguimiento":"/mi-progreso?desde="+desde+"&hasta="+hasta);
  m.addAttribute("entrenador",entrenador);m.addAttribute("desde",desde);m.addAttribute("hasta",hasta);
  try{m.addAttribute("resumen",resumen.calcular(c,desde,hasta));m.addAttribute("ultimoEntrenamiento",resumen.ultimo(c,desde,hasta));m.addAttribute("entrenamientosPeriodo",resumen.entrenamientos(c,desde,hasta));}catch(IllegalArgumentException e){m.addAttribute("error",e.getMessage());}
  return "mi-progreso";
 }
}
