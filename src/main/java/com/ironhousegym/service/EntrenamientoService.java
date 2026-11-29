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
 private final AsignacionEntrenadorService asignacion;
 private final PlanificacionRutinaService planificacion;
 private final BitacoraClienteService bitacora;
 public EntrenamientoService(UsuarioRepository u,MembresiaRepository m,RutinaRepository r,
  EjercicioRutinaRepository e,SesionEntrenamientoRepository s,MovimientoService a,AsignacionEntrenadorService asignacion,PlanificacionRutinaService planificacion,BitacoraClienteService bitacora){
  usuarios=u;membresias=m;rutinas=r;ejercicios=e;sesiones=s;movimientos=a;this.asignacion=asignacion;this.planificacion=planificacion;this.bitacora=bitacora;
 }
 public Usuario actor(String correo,Rol rol){
  return usuarios.findByCorreo(correo).filter(u->u.isActivo() && u.getRol()==rol)
   .orElseThrow(()->new AccessDeniedException("No tienes acceso a esta operación."));
 }
 public List<Membresia> asignaciones(Usuario entrenador){return asignacion.asignaciones(entrenador);}
 public List<Usuario> clientesAsignados(Usuario entrenador){return asignacion.clientesAsignados(entrenador);}
 public Usuario clienteAsignado(Usuario entrenador,Long id){return asignacion.clienteAsignado(entrenador,id);}
 public List<Rutina> rutinasEntrenador(Usuario entrenador){
  var asignados=clientesAsignados(entrenador).stream().map(Usuario::getId).collect(java.util.stream.Collectors.toSet());
  var resultado=new java.util.LinkedHashMap<Long,Rutina>();
  for(var r:rutinas.findByEntrenador_IdOrderByIdDesc(entrenador.getId()))if(asignados.contains(r.getCliente().getId()))resultado.put(r.getId(),r);
  for(var id:asignados)for(var r:rutinas.findByCliente_IdAndEstadoOrderByIdDesc(id,"PUBLICADA"))resultado.putIfAbsent(r.getId(),r);
  return resultado.values().stream().sorted(java.util.Comparator.comparing(Rutina::getId).reversed()).toList();
 }
 public Map<Long,Integer> versionesRutinas(List<Rutina> visibles) {
  Map<Long,Integer> versiones=new HashMap<>();
  // Los objetos de otra consulta pueden estar separados de su sesión Hibernate.
  // Recarga solo los identificadores ya autorizados dentro de esta transacción.
  var ids=visibles.stream().map(Rutina::getId).toList();
  for(var rutina:rutinas.findAllById(ids)) {
   var numero=com.ironhousegym.domain.VersionRutina.numero(rutina);
   if(numero!=null)versiones.put(rutina.getId(),numero);
  }
  return versiones;
 }
 public org.springframework.data.domain.Page<SesionEntrenamiento> historialFiltrado(Usuario cliente,LocalDate desde,LocalDate hasta,String estado,int pagina,int tamano) {
  if(desde!=null&&hasta!=null&&desde.isAfter(hasta))throw new IllegalArgumentException("La fecha desde no puede ser posterior a hasta.");
  if(pagina<0||pagina>100000||tamano<1||tamano>100)throw new IllegalArgumentException("Selecciona una página válida y entre 1 y 100 resultados.");
  String filtro=estado==null?"":estado.trim();
  if(!filtro.isEmpty()&&!Set.of("BORRADOR","COMPLETADO").contains(filtro))throw new IllegalArgumentException("Selecciona Todos, Borrador o Confirmado.");
  org.springframework.data.jpa.domain.Specification<SesionEntrenamiento> spec=(root,query,b)->{
   var condiciones=new ArrayList<jakarta.persistence.criteria.Predicate>();
   condiciones.add(b.equal(root.get("cliente").get("id"),cliente.getId()));
   if(desde!=null)condiciones.add(b.greaterThanOrEqualTo(root.get("fecha"),desde));
   if(hasta!=null)condiciones.add(b.lessThanOrEqualTo(root.get("fecha"),hasta));
   if(!filtro.isEmpty())condiciones.add(b.equal(root.get("estado"),filtro));
   return b.and(condiciones.toArray(jakarta.persistence.criteria.Predicate[]::new));
  };
  return sesiones.findAll(spec,org.springframework.data.domain.PageRequest.of(pagina,tamano,org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Order.desc("fecha"),org.springframework.data.domain.Sort.Order.desc("id"))));
 }
 public List<Rutina> rutinasCliente(Usuario cliente){
  return rutinas.findByCliente_IdAndEstadoOrderByIdDesc(cliente.getId(),"PUBLICADA").stream().sorted(com.ironhousegym.domain.RutinaVigencia.ORDEN.reversed()).toList();
 }
 public Long rutinaActualId(Usuario cliente){return com.ironhousegym.domain.RutinaVigencia.actual(rutinasCliente(cliente)).map(Rutina::getId).orElse(null);}
 @Transactional public Rutina nuevaVersion(Usuario entrenador,Long origenId){return planificacion.nuevaVersion(entrenador,origenId);}
 public Rutina rutinaEntrenador(Usuario entrenador,Long id){
  var r=rutinas.findById(id).orElseThrow(()->noExiste());
  if(!r.getEntrenador().getId().equals(entrenador.getId())&&!"PUBLICADA".equals(r.getEstado()))throw new AccessDeniedException("Esta rutina no te pertenece.");
  clienteAsignado(entrenador,r.getCliente().getId());return r;
 }
 public Rutina rutinaCliente(Usuario cliente,Long id){
  var r=rutinas.findById(id).orElseThrow(()->noExiste());
  if(!r.getCliente().getId().equals(cliente.getId()) || !"PUBLICADA".equals(r.getEstado()))
   throw new AccessDeniedException("No tienes acceso a esta rutina.");return r;
 }
 public List<EjercicioRutina> ejercicios(Long rutinaId){return planificacion.ejerciciosActuales(rutinas.findById(rutinaId).orElseThrow(()->noExiste()));}
 public List<SesionPlanVista> sesionesPlan(Long rutinaId){return planificacion.sesionesActuales(rutinas.findById(rutinaId).orElseThrow(()->noExiste()));}
 public RutinaForm formulario(Rutina r){return planificacion.formulario(r);}
 @Transactional public Rutina guardarRutina(Usuario entrenador,Long clienteId,RutinaForm f){return planificacion.guardar(entrenador,clienteId,f);}
 @Transactional public void publicar(Usuario entrenador,Long id){planificacion.publicar(entrenador,id);}
 public List<SesionEntrenamiento> historial(Usuario cliente){return sesiones.findByCliente_IdOrderByFechaDescIdDesc(cliente.getId());}
 public List<SesionEntrenamiento> seguimiento(Usuario entrenador){
  var ids=clientesAsignados(entrenador).stream().map(Usuario::getId).collect(java.util.stream.Collectors.toSet());
  return sesiones.findByEstadoOrderByFechaDescIdDesc("COMPLETADO").stream()
   .filter(s->"COMPLETADO".equals(s.getEstado()) && ids.contains(s.getCliente().getId())).toList();
 }
 public SesionEntrenamiento sesionCliente(Usuario cliente,Long id){
  var s=sesiones.findById(id).orElseThrow(()->noExiste());
  if(!s.getCliente().getId().equals(cliente.getId()))throw new AccessDeniedException("Esta sesión no te pertenece.");return s;
 }
 public SesionEntrenamiento sesionEntrenador(Usuario entrenador,Long id){
  var s=sesiones.findById(id).orElseThrow(()->noExiste());
  if(!"COMPLETADO".equals(s.getEstado()))
   throw new AccessDeniedException("No tienes acceso a esta sesión.");
  clienteAsignado(entrenador,s.getCliente().getId());return s;
 }
 public SesionForm formularioSesion(SesionEntrenamiento s){
  if(!"BORRADOR".equals(s.getEstado()))throw new IllegalArgumentException("La sesión completada no se puede editar.");
  var f=new SesionForm();f.setId(s.getId());f.setFecha(s.getFecha());f.setObservaciones(s.getObservaciones());f.setResultados(s.getResultados());f.setFinalizar(false);return f;
 }
 @Transactional
 public SesionEntrenamiento guardarSesion(Usuario cliente,Long rutinaId,SesionForm f){
  return bitacora.guardar(cliente,rutinaId,f);
 }
 @Transactional
 public void comentar(Usuario entrenador,Long id,String comentario){
  var s=sesionEntrenador(entrenador,id);if(!s.getRutina().getEntrenador().getId().equals(entrenador.getId()))throw new AccessDeniedException("Solo el autor puede modificar su comentario de seguimiento.");s.setComentarioEntrenador(texto(comentario,2000,true,"comentario"));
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
