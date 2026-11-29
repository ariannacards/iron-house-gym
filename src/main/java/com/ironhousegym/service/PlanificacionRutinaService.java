package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.dto.*;
import com.ironhousegym.repository.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import static com.ironhousegym.validation.DatosEntrenamiento.*;

@Service @Transactional(readOnly=true)
public class PlanificacionRutinaService {
 private final RutinaRepository rutinas;
 private final EjercicioRutinaRepository ejercicios;
 private final SesionPlanificadaRepository sesiones;
 private final EjercicioCatalogoRepository catalogo;
 private final UsuarioRepository usuarios;
 private final AsignacionEntrenadorService asignaciones;
 private final EvaluacionClienteService evaluaciones;
 private final MovimientoService movimientos;
 public PlanificacionRutinaService(RutinaRepository rutinas,EjercicioRutinaRepository ejercicios,SesionPlanificadaRepository sesiones,EjercicioCatalogoRepository catalogo,UsuarioRepository usuarios,AsignacionEntrenadorService asignaciones,EvaluacionClienteService evaluaciones,MovimientoService movimientos){this.rutinas=rutinas;this.ejercicios=ejercicios;this.sesiones=sesiones;this.catalogo=catalogo;this.usuarios=usuarios;this.asignaciones=asignaciones;this.evaluaciones=evaluaciones;this.movimientos=movimientos;}
 private void propietario(Rutina r,Usuario actor){if(!r.getEntrenador().getId().equals(actor.getId()))throw new AccessDeniedException("Esta rutina no te pertenece.");asignaciones.clienteAsignado(actor,r.getCliente().getId());}
 @Transactional
 public Rutina guardar(Usuario recibido,Long clienteId,RutinaForm f){
  var actor=asignaciones.actor(recibido.getCorreo());
  if(Boolean.TRUE.equals(f.getPublicar()))throw new IllegalArgumentException("Guarda primero la rutina en Borrador y utiliza después Publicar.");
  ProgramaBExperience programa=ProgramaBExperience.validar(f.getPrograma());
  Rutina r=f.getId()==null?new Rutina():rutinas.bloquearPlan(f.getId()).orElseThrow(()->new IllegalArgumentException("No se encontró la rutina."));
  usuarios.bloquearCliente(clienteId).orElseThrow(()->new IllegalArgumentException("No se encontró el cliente."));
  var cliente=asignaciones.clienteAsignado(actor,clienteId);
  if(f.getId()!=null){propietario(r,actor);if(!r.getCliente().getId().equals(clienteId))throw new AccessDeniedException("El cliente no coincide con la rutina.");if(!"BORRADOR".equals(r.getEstado()))throw new IllegalArgumentException("Una rutina Publicada es inmutable. Crea otro Borrador.");if(r.getEvaluacionReferencia()==null)throw new IllegalArgumentException("Conserva el Borrador anterior y crea otro con evaluación estructurada.");}
  var evaluacion=evaluaciones.autorizada(f.getEvaluacionId(),clienteId,actor);
  r.setTitulo(texto(f.getTitulo(),100,true,"título"));r.setCliente(cliente);r.setEntrenador(actor);
  r.setEvaluacionReferencia(evaluacion);r.setProgramaValidado(programa);r.setPrograma(programa.getEtiqueta());
  r.setObjetivo(f.getObjetivo()==null||f.getObjetivo().isBlank()?evaluacion.getObjetivos():texto(f.getObjetivo(),500,true,"objetivo"));r.setEvaluacion(evaluacion.getExperiencia()+"\n"+evaluacion.getObservaciones());
  r.setEstado("BORRADOR");if(r.getFechaCreacion()==null)r.setFechaCreacion(LocalDateTime.now());
  r.setEstructuraVersion(r.getEstructuraVersion()+1);rutinas.saveAndFlush(r);
  var dias=f.getSesiones()==null?List.<SesionPlanForm>of():f.getSesiones();
  if(dias.size()>50)throw new IllegalArgumentException("El máximo es 50 sesiones por versión.");
  Set<String> nombres=new HashSet<>();int orden=0,total=0;
  for(var dia:dias){
   String nombre=texto(dia.getNombre(),100,true,"nombre de sesión");if(!nombres.add(clave(nombre)))throw new IllegalArgumentException("No repitas el nombre de una sesión.");
   var s=new SesionPlanificada();s.setRutina(r);s.setVersion(r.getEstructuraVersion());s.setOrden(++orden);s.setNombre(nombre);sesiones.saveAndFlush(s);
   var prescripciones=dia.getEjercicios()==null?List.<EjercicioPlanForm>of():dia.getEjercicios();int posicion=0;
   for(var p:prescripciones){
    if(++total>200)throw new IllegalArgumentException("El máximo es 200 ejercicios por versión.");
    var c=catalogo.findById(p.getCatalogoId()==null?-1L:p.getCatalogoId()).orElseThrow(()->new IllegalArgumentException("Selecciona un ejercicio del catálogo."));
    var e=new EjercicioRutina();e.setRutina(r);e.setSesionPlan(s);e.setCatalogo(c);e.setOrden(++posicion);e.setNombre(c.getNombre());
    e.setSeries(numero(p.getSeries(),1,50,"Series"));e.setRepeticiones(String.valueOf(numero(p.getRepeticiones(),1,1000,"Repeticiones")));
    e.setDescansoSegundos(numero(p.getDescansoSegundos()==null?0:p.getDescansoSegundos(),0,1800,"Descanso"));
    e.setInstruccionesEspecificas(texto(p.getInstrucciones(),2000,false,"instrucciones específicas"));
    e.setDescripcionCatalogo(c.getDescripcion());e.setInstruccionesCatalogo(c.getInstrucciones());e.setImagenCatalogo(c.getImagenUrl());ejercicios.save(e);
   }
  }
  movimientos.registrarComo(actor.getCorreo(),"RUTINA_BORRADOR","Rutina #"+r.getId()+"; versión "+r.getEstructuraVersion());return r;
 }
 public List<EjercicioRutina> ejerciciosActuales(Rutina r){
  var todos=ejercicios.findByRutina_IdOrderByIdAsc(r.getId());
  if(r.getEvaluacionReferencia()==null&&r.getEstructuraVersion()==0)return todos;
  return todos.stream().filter(e->e.getSesionPlan()!=null&&e.getSesionPlan().getVersion()==r.getEstructuraVersion())
   .sorted(Comparator.comparingInt((EjercicioRutina e)->e.getSesionPlan().getOrden()).thenComparingInt(EjercicioRutina::getOrden)).toList();
 }
 public List<SesionPlanVista> sesionesActuales(Rutina r){
  var e=ejerciciosActuales(r);return sesiones.findByRutina_IdAndVersionOrderByOrdenAsc(r.getId(),r.getEstructuraVersion()).stream()
   .map(s->new SesionPlanVista(s.getNombre(),e.stream().filter(p->p.getSesionPlan().getId().equals(s.getId())).toList())).toList();
 }
 public RutinaForm formulario(Rutina r){
  var f=new RutinaForm();f.setId(r.getId());f.setTitulo(r.getTitulo());f.setObjetivo(r.getObjetivo());
  f.setEvaluacionId(r.getEvaluacionReferencia()==null?null:r.getEvaluacionReferencia().getId());f.setPrograma(r.getProgramaValidado()==null?null:r.getProgramaValidado().name());f.setPublicar(false);
  for(var s:sesionesActuales(r)){var dia=new SesionPlanForm();dia.setNombre(s.nombre());for(var e:s.ejercicios()){var p=new EjercicioPlanForm();p.setCatalogoId(e.getCatalogo().getId());p.setSeries(e.getSeries());p.setRepeticiones(Integer.valueOf(e.getRepeticiones()));p.setDescansoSegundos(e.getDescansoSegundos());p.setInstrucciones(e.getInstruccionesEspecificas());dia.getEjercicios().add(p);}f.getSesiones().add(dia);}return f;
 }
 @Transactional
 public void publicar(Usuario recibido,Long id){
  var actor=asignaciones.actor(recibido.getCorreo());var r=rutinas.bloquearPlan(id).orElseThrow(()->new IllegalArgumentException("No se encontró la rutina."));
  usuarios.bloquearCliente(r.getCliente().getId()).orElseThrow();propietario(r,actor);
  if(!"BORRADOR".equals(r.getEstado()))throw new IllegalArgumentException("La rutina ya fue Publicada.");
  if(r.getEvaluacionReferencia()==null)throw new IllegalArgumentException("La rutina requiere una evaluación estructurada; conserva el legado y crea otro Borrador.");
  evaluaciones.autorizada(r.getEvaluacionReferencia().getId(),r.getCliente().getId(),actor);
  if(r.getProgramaValidado()==null)throw new IllegalArgumentException("Selecciona un programa B-Experience.");
  var plan=sesionesActuales(r);if(plan.isEmpty()||plan.stream().anyMatch(s->s.ejercicios().isEmpty()))throw new IllegalArgumentException("Agrega al menos una sesión y un ejercicio en cada sesión antes de publicar.");
  if(ejerciciosActuales(r).stream().anyMatch(e->e.getCatalogo()==null||e.getSeries()==null||e.getSeries()<1||e.getRepeticiones()==null))throw new IllegalArgumentException("Completa la prescripción de los ejercicios.");
  r.setEstado("PUBLICADA");r.setPublicadaEn(LocalDateTime.now(java.time.ZoneId.of("America/Lima")));rutinas.save(r);movimientos.registrarComo(actor.getCorreo(),"RUTINA_PUBLICADA","Rutina #"+id+"; versión "+r.getEstructuraVersion());
 }

 @Transactional
 public Rutina nuevaVersion(Usuario recibido,Long origenId){
  var actor=asignaciones.actor(recibido.getCorreo());
  var origen=rutinas.findById(origenId).orElseThrow(()->new IllegalArgumentException("No se encontró la rutina original."));
  asignaciones.clienteAsignado(actor,origen.getCliente().getId());
  usuarios.bloquearCliente(origen.getCliente().getId()).orElseThrow();
  if(!"PUBLICADA".equals(origen.getEstado()))throw new IllegalArgumentException("Solo puedes preparar una nueva versión desde una rutina publicada.");
  var existente=rutinas.findFirstByOrigen_IdAndEstadoOrderByIdDesc(origenId,"BORRADOR");
  if(existente.isPresent()){
   if(!existente.get().getEntrenador().getId().equals(actor.getId()))throw new org.springframework.security.access.AccessDeniedException("Existe un borrador de esta actualización que requiere revisar su asignación.");
   return existente.get();
  }
  var form=formulario(origen);form.setId(null);form.setPublicar(false);
  var copia=guardar(actor,origen.getCliente().getId(),form);copia.setOrigen(origen);rutinas.save(copia);
  movimientos.registrarComo(actor.getCorreo(),"RUTINA_VERSION_CREADA","Rutina #"+copia.getId()+"; origen #"+origenId);
  return copia;
 }
}
