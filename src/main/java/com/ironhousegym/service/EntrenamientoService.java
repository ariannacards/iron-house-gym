package com.ironhousegym.service;

import com.ironhousegym.entity.*;
import com.ironhousegym.dto.*;
import com.ironhousegym.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class EntrenamientoService {
 private final UsuarioRepository usuarios;
 private final MembresiaRepository membresias;
 private final RutinaRepository rutinas;
 private final EjercicioRutinaRepository ejercicios;
 private final SesionEntrenamientoRepository sesiones;
 private final MovimientoService movimientos;
 public EntrenamientoService(UsuarioRepository u,MembresiaRepository m,RutinaRepository r,
  EjercicioRutinaRepository e,SesionEntrenamientoRepository s,MovimientoService a){
  usuarios=u;membresias=m;rutinas=r;ejercicios=e;sesiones=s;movimientos=a;
 }
 public Usuario actor(String correo,Rol rol){
  return usuarios.findByCorreo(correo).filter(u->u.isActivo() && u.getRol()==rol)
   .orElseThrow(()->new AccessDeniedException("No tienes acceso a esta operación."));
 }
 public List<Membresia> asignaciones(Usuario entrenador){
  return membresias.findAllByOrderByIdDesc().stream()
   .filter(m->m.getEntrenador().getId().equals(entrenador.getId()) && m.getCliente().isActivo()
    && m.getEstado()==EstadoMembresia.VIGENTE && !m.getFechaInicio().isAfter(LocalDate.now())).toList();
 }
 public Usuario clienteAsignado(Usuario entrenador,Long id){
  return asignaciones(entrenador).stream().map(Membresia::getCliente).filter(c->c.getId().equals(id)).findFirst()
   .orElseThrow(()->new AccessDeniedException("El cliente no tiene una membresía vigente asignada a ti."));
 }
 public List<Rutina> rutinasEntrenador(Usuario entrenador){
  return rutinas.findByEntrenador_IdOrderByIdDesc(entrenador.getId());
 }
 public List<Rutina> rutinasCliente(Usuario cliente){
  return rutinas.findByCliente_IdAndEstadoOrderByIdDesc(cliente.getId(),"PUBLICADA");
 }
 public Rutina rutinaEntrenador(Usuario entrenador,Long id){
  var r=rutinas.findById(id).orElseThrow(()->noExiste());
  if(!r.getEntrenador().getId().equals(entrenador.getId()))throw new AccessDeniedException("Esta rutina no te pertenece.");
  clienteAsignado(entrenador,r.getCliente().getId());return r;
 }
 public Rutina rutinaCliente(Usuario cliente,Long id){
  var r=rutinas.findById(id).orElseThrow(()->noExiste());
  if(!r.getCliente().getId().equals(cliente.getId()) || !"PUBLICADA".equals(r.getEstado()))
   throw new AccessDeniedException("No tienes acceso a esta rutina.");return r;
 }
 public List<EjercicioRutina> ejercicios(Long rutinaId){return ejercicios.findByRutina_IdOrderByIdAsc(rutinaId);}
 public RutinaForm formulario(Rutina r){
  var f=new RutinaForm();f.setId(r.getId());f.setTitulo(r.getTitulo());f.setObjetivo(r.getObjetivo());
  f.setEvaluacion(r.getEvaluacion());f.setPrograma(r.getPrograma());f.setPublicar(false);
  f.setEjercicios(ejercicios(r.getId()).stream().map(e->e.getNombre()+"|"+e.getSeries()+"|"+e.getRepeticiones()+"|"+e.getDescansoSegundos()).collect(java.util.stream.Collectors.joining("\n")));return f;
 }
 @Transactional
 public Rutina guardarRutina(Usuario entrenador,Long clienteId,RutinaForm f){
  var cliente=clienteAsignado(entrenador,clienteId);
  String titulo=texto(f.getTitulo(),100,true,"título");
  String objetivo=texto(f.getObjetivo(),500,true,"objetivo");
  String evaluacion=texto(f.getEvaluacion(),2000,false,"evaluación");
  String programa=texto(f.getPrograma(),2000,false,"programa");
  List<EjercicioRutina> nuevos=parsear(f.getEjercicios());
  if(Boolean.TRUE.equals(f.getPublicar()) && nuevos.isEmpty())throw new IllegalArgumentException("Agrega al menos un ejercicio antes de publicar.");
  Rutina r=f.getId()==null?new Rutina():rutinaEntrenador(entrenador,f.getId());
  if(r.getId()!=null && (!r.getCliente().getId().equals(clienteId) || !"BORRADOR".equals(r.getEstado())))
   throw new IllegalArgumentException("Solo puedes editar borradores de este cliente.");
  boolean nueva=r.getId()==null;
  r.setCliente(cliente);r.setEntrenador(entrenador);r.setTitulo(titulo);r.setObjetivo(objetivo);
  r.setEvaluacion(evaluacion);r.setPrograma(programa);
  if(nueva)r.setFechaCreacion(LocalDateTime.now());
  r.setEstado(Boolean.TRUE.equals(f.getPublicar())?"PUBLICADA":"BORRADOR");
  rutinas.saveAndFlush(r);
  if(!nueva){ejercicios.deleteByRutina_Id(r.getId());ejercicios.flush();}
  for(var e:nuevos)e.setRutina(r);ejercicios.saveAll(nuevos);
  movimientos.registrar("RUTINA_"+r.getEstado(),"Rutina #"+r.getId()+", cliente #"+clienteId);return r;
 }
 @Transactional
 public void publicar(Usuario entrenador,Long id){
  var r=rutinaEntrenador(entrenador,id);
  if(!"BORRADOR".equals(r.getEstado()))throw new IllegalArgumentException("La rutina ya está publicada.");
  if(ejercicios(id).isEmpty())throw new IllegalArgumentException("Agrega al menos un ejercicio antes de publicar.");
  r.setEstado("PUBLICADA");rutinas.save(r);movimientos.registrar("RUTINA_PUBLICADA","Rutina #"+id);
 }
 private List<EjercicioRutina> parsear(String texto){
  List<EjercicioRutina> lista=new ArrayList<>();
  if(texto==null || texto.isBlank())return lista;
  if(texto.length()>10000)throw new IllegalArgumentException("La lista de ejercicios es demasiado larga.");
  for(String linea:texto.split("\\R")){
   if(linea.isBlank())continue;
   if(lista.size()>=30)throw new IllegalArgumentException("Una rutina admite hasta 30 ejercicios.");
   String[] p=linea.split("\\|",-1);
   if(p.length!=4)throw new IllegalArgumentException("Usa un ejercicio por línea: Nombre|series|repeticiones|descanso en segundos.");
   var e=new EjercicioRutina();e.setNombre(texto(p[0],100,true,"nombre del ejercicio"));e.setRepeticiones(texto(p[2],50,true,"repeticiones"));
   try{e.setSeries(Integer.valueOf(p[1].trim()));e.setDescansoSegundos(Integer.valueOf(p[3].trim()));}
   catch(NumberFormatException ex){throw new IllegalArgumentException("Las series y el descanso deben ser números enteros.");}
   if(e.getSeries()<1 || e.getSeries()>50 || e.getDescansoSegundos()<0 || e.getDescansoSegundos()>1800)
    throw new IllegalArgumentException("Usa de 1 a 50 series y descanso de 0 a 1800 segundos.");
   lista.add(e);
  }return lista;
 }
 public List<SesionEntrenamiento> historial(Usuario cliente){return sesiones.findByCliente_IdOrderByFechaDescIdDesc(cliente.getId());}
 public List<SesionEntrenamiento> seguimiento(Usuario entrenador){
  var ids=asignaciones(entrenador).stream().map(m->m.getCliente().getId()).collect(java.util.stream.Collectors.toSet());
  return sesiones.findByRutina_Entrenador_IdOrderByFechaDescIdDesc(entrenador.getId()).stream()
   .filter(s->"COMPLETADO".equals(s.getEstado()) && ids.contains(s.getCliente().getId())).toList();
 }
 public SesionEntrenamiento sesionCliente(Usuario cliente,Long id){
  var s=sesiones.findById(id).orElseThrow(()->noExiste());
  if(!s.getCliente().getId().equals(cliente.getId()))throw new AccessDeniedException("Esta sesión no te pertenece.");return s;
 }
 public SesionEntrenamiento sesionEntrenador(Usuario entrenador,Long id){
  var s=sesiones.findById(id).orElseThrow(()->noExiste());
  if(!s.getRutina().getEntrenador().getId().equals(entrenador.getId()) || !"COMPLETADO".equals(s.getEstado()))
   throw new AccessDeniedException("No tienes acceso a esta sesión.");
  clienteAsignado(entrenador,s.getCliente().getId());return s;
 }
 public SesionForm formularioSesion(SesionEntrenamiento s){
  if(!"BORRADOR".equals(s.getEstado()))throw new IllegalArgumentException("La sesión completada no se puede editar.");
  var f=new SesionForm();f.setId(s.getId());f.setFecha(s.getFecha());f.setObservaciones(s.getObservaciones());f.setResultados(s.getResultados());f.setFinalizar(false);return f;
 }
 @Transactional
 public SesionEntrenamiento guardarSesion(Usuario cliente,Long rutinaId,SesionForm f){
  var r=rutinaCliente(cliente,rutinaId);
  clienteAsignado(r.getEntrenador(),cliente.getId());
  if(f.getFecha()==null || f.getFecha().isAfter(LocalDate.now()))throw new IllegalArgumentException("Ingresa una fecha válida que no sea futura.");
  var observaciones=texto(f.getObservaciones(),2000,false,"observaciones");
  var resultados=texto(f.getResultados(),4000,Boolean.TRUE.equals(f.getFinalizar()),"resultados");
  var s=f.getId()==null?new SesionEntrenamiento():sesionCliente(cliente,f.getId());
  if(s.getId()!=null && (!"BORRADOR".equals(s.getEstado()) || !s.getRutina().getId().equals(rutinaId)))
   throw new IllegalArgumentException("Solo puedes editar borradores de esta rutina.");
  s.setRutina(r);s.setCliente(cliente);s.setFecha(f.getFecha());s.setObservaciones(observaciones);s.setResultados(resultados);
  s.setEstado(Boolean.TRUE.equals(f.getFinalizar())?"COMPLETADO":"BORRADOR");sesiones.saveAndFlush(s);
  movimientos.registrar("ENTRENAMIENTO_"+s.getEstado(),"Sesión #"+s.getId()+", rutina #"+rutinaId);return s;
 }
 @Transactional
 public void comentar(Usuario entrenador,Long id,String comentario){
  var s=sesionEntrenador(entrenador,id);s.setComentarioEntrenador(texto(comentario,2000,true,"comentario"));
  sesiones.save(s);movimientos.registrar("SEGUIMIENTO_REGISTRADO","Sesión #"+id);
 }
 public List<Membresia> membresiasCliente(Usuario cliente){
  return membresias.findAllByOrderByIdDesc().stream().filter(m->m.getCliente().getId().equals(cliente.getId())).toList();
 }
 private String texto(String valor,int max,boolean obligatorio,String campo){
  String limpio=valor==null?"":valor.trim();
  if((obligatorio && limpio.isBlank()) || limpio.length()>max)throw new IllegalArgumentException("Revisa "+campo+" (máximo "+max+" caracteres).");return limpio;
 }
 private ResponseStatusException noExiste(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"No se encontró el registro.");}
}
