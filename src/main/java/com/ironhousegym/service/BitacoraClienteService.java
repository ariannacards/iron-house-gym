package com.ironhousegym.service;

import com.ironhousegym.entity.*;
import com.ironhousegym.dto.*;
import com.ironhousegym.repository.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

/** Prescripción y resultados reales son objetos distintos. Ninguna escritura borra historia. */
@Service @Transactional(readOnly=true)
public class BitacoraClienteService {
 private final UsuarioRepository usuarios; private final MembresiaRepository membresias;
 private final RutinaRepository rutinas; private final SesionPlanificadaRepository planes;
 private final EjercicioRutinaRepository ejercicios; private final SesionEntrenamientoRepository sesiones;
 private final ResultadoSerieRepository resultados; private final MovimientoService movimientos;
 public BitacoraClienteService(UsuarioRepository u,MembresiaRepository m,RutinaRepository r,SesionPlanificadaRepository p,EjercicioRutinaRepository e,SesionEntrenamientoRepository s,ResultadoSerieRepository rs,MovimientoService a){usuarios=u;membresias=m;rutinas=r;planes=p;ejercicios=e;sesiones=s;resultados=rs;movimientos=a;}
 public static LocalDate hoy(){return LocalDate.now(ZoneId.of("America/Lima"));}
 @Transactional
 public SesionEntrenamiento iniciar(Usuario cliente,Long rutina,Long plan){
  var c=usuarios.bloquearCliente(cliente.getId()).orElseThrow(()->new AccessDeniedException("No tienes acceso."));
  propia(c,rutina);utilizable(c,rutina);vigente(c);planValido(c,rutina,plan);
  var existente=sesiones.findFirstByCliente_IdAndRutina_IdAndSesionPlan_IdAndEstadoOrderByIdDesc(c.getId(),rutina,plan,"BORRADOR");
  if(existente.isPresent())return existente.get();
  var formulario=nuevo(c,rutina,plan);
  // Iniciar conserva un borrador vacío: la prescripción no es un resultado real.
  formulario.getSeries().clear();
  return guardar(c,rutina,formulario);
 }
 private Usuario activo(Usuario recibido){return usuarios.findById(recibido.getId()).filter(u->u.isActivo()&&u.getRol()==Rol.CLIENTE).orElseThrow(()->new AccessDeniedException("No tienes acceso a esta operación."));}
 public Rutina propia(Usuario cliente,Long id){activo(cliente);return rutinas.findById(id).filter(r->r.getCliente().getId().equals(cliente.getId())&&"PUBLICADA".equals(r.getEstado())).orElseThrow(()->new AccessDeniedException("No tienes acceso a esta rutina."));}
 private void utilizable(Usuario cliente,Long id){
  var actual=com.ironhousegym.domain.RutinaVigencia.actual(rutinas.findByCliente_IdAndEstadoOrderByIdDesc(cliente.getId(),"PUBLICADA"));
  if(actual.isEmpty()||!actual.get().getId().equals(id))throw new IllegalArgumentException("Esta rutina es anterior y solo permite consulta. Registra tus entrenamientos desde la rutina actual.");
 }
 public List<SesionPlanificada> planes(Usuario c,Long id){var r=propia(c,id);return planes.findAll().stream().filter(p->p.getRutina().getId().equals(id)&&p.getVersion()==r.getEstructuraVersion()).sorted(Comparator.comparingInt(SesionPlanificada::getOrden)).toList();}
 public List<EjercicioRutina> ejercicios(Usuario c,Long rutina,Long plan){var p=planValido(c,rutina,plan);return ejercicios.findAll().stream().filter(e->e.getSesionPlan()!=null&&e.getSesionPlan().getId().equals(p.getId())).sorted(Comparator.comparingInt(EjercicioRutina::getOrden)).toList();}
 private SesionPlanificada planValido(Usuario c,Long rutina,Long plan){var r=propia(c,rutina);if(plan==null)throw new IllegalArgumentException("Selecciona una sesión planificada de tu rutina.");return planes.findById(plan).filter(p->p.getRutina().getId().equals(rutina)&&p.getVersion()==r.getEstructuraVersion()).orElseThrow(()->new AccessDeniedException("La sesión no pertenece a tu rutina publicada."));}
 private void vigente(Usuario c){boolean ok=membresias.findAllByOrderByIdDesc().stream().anyMatch(m->m.getCliente().getId().equals(c.getId())&&m.getEstado()==EstadoMembresia.VIGENTE&&!m.getFechaInicio().isAfter(hoy())&&!m.getFechaVencimiento().isBefore(hoy()));if(!ok)throw new IllegalArgumentException("Necesitas una membresía Vigente para registrar o modificar entrenamientos. Tu historial sigue disponible.");}
 public SesionForm nuevo(Usuario c,Long rutina,Long plan){propia(c,rutina);utilizable(c,rutina);vigente(c);var f=new SesionForm();f.setFecha(hoy());f.setFinalizar(false);f.setTokenRegistro(UUID.randomUUID().toString());f.setSesionPlanId(plan);if(plan!=null){for(var e:ejercicios(c,rutina,plan)){for(int i=1;i<=e.getSeries();i++){var s=new SerieRealForm();s.setEjercicioId(e.getId());s.setNumero(i);f.getSeries().add(s);}}}return f;}
 public SesionEntrenamiento propiaSesion(Usuario c,Long id){activo(c);return sesiones.findById(id).filter(s->s.getCliente().getId().equals(c.getId())).orElseThrow(()->new AccessDeniedException("No tienes acceso a esta sesión."));}
 public List<ResultadoSerie> detalle(SesionEntrenamiento s){return resultados.findBySesion_IdAndRevisionOrderByEjercicio_IdAscNumeroAsc(s.getId(),s.getRevision());}
 private void validarContinuacion(Usuario c,SesionEntrenamiento s) {
  if(!"BORRADOR".equals(s.getEstado()))throw new IllegalArgumentException("Este entrenamiento está confirmado y solo permite consulta.");
  utilizable(c,s.getRutina().getId());
  vigente(c);
  if(s.getSesionPlan()==null)throw new IllegalArgumentException("Este borrador histórico de texto libre solo permite consulta.");
 }
 public String motivoNoEditable(Usuario c,Long id) {
  var s=propiaSesion(c,id);
  try { validarContinuacion(c,s); return null; }
  catch(IllegalArgumentException ex) { return ex.getMessage(); }
 }
 public SesionForm formulario(Usuario c,Long id) {
  var s=propiaSesion(c,id);
  validarContinuacion(c,s);
  var f=new SesionForm();
  f.setId(id);f.setFecha(s.getFecha());f.setObservaciones(s.getObservaciones());f.setFinalizar(false);
  f.setSesionPlanId(s.getSesionPlan().getId());f.setTokenRegistro(s.getTokenRegistro());
  for(var x:detalle(s)){
   var row=new SerieRealForm();row.setEjercicioId(x.getEjercicio().getId());row.setNumero(x.getNumero());
   row.setRepeticiones(x.getRepeticiones());row.setPeso(x.getPeso());row.setObservaciones(x.getObservaciones());
   f.getSeries().add(row);
  }
  return f;
 }
 private void validarSeriesReales(SesionForm f,Map<Long,EjercicioRutina> permitidos) {
  if(f.getSeries()==null)throw new IllegalArgumentException("Revisa los resultados por serie.");
  Map<String,String> errores=new LinkedHashMap<>();
  Set<String> numeros=new HashSet<>();
  for(int i=0;i<f.getSeries().size();i++){
   var row=f.getSeries().get(i);String campo="series["+i+"].";
   if(row==null||!permitidos.containsKey(row.getEjercicioId()))throw new AccessDeniedException("El ejercicio no pertenece a la sesión seleccionada.");
   if(row.getNumero()==null||row.getNumero()<1||!numeros.add(row.getEjercicioId()+":"+row.getNumero()))
    errores.put(campo+"numero","La serie debe tener un número positivo y único.");
   if(row.getRepeticiones()==null&&Boolean.TRUE.equals(f.getFinalizar()))
    errores.put(campo+"repeticiones","Completa las repeticiones o quita la serie no realizada.");
   else if(row.getRepeticiones()!=null&&row.getRepeticiones()<0)
    errores.put(campo+"repeticiones","Las repeticiones no pueden ser negativas.");
   try {peso(row.getPeso());}catch(IllegalArgumentException ex){errores.put(campo+"peso",ex.getMessage());}
   try {texto(row.getObservaciones());}catch(IllegalArgumentException ex){errores.put(campo+"observaciones",ex.getMessage());}
  }
  if(!errores.isEmpty())throw new com.ironhousegym.validation.SeriesRealesInvalidasException(errores);
 }

 private String texto(String s){s=s==null?"":s.trim();if(s.length()>2000)throw new IllegalArgumentException("Las observaciones no pueden superar 2000 caracteres.");return s;}
 public static BigDecimal peso(BigDecimal p){if(p==null)return null;if(p.signum()<0||p.stripTrailingZeros().scale()>3||p.precision()-p.scale()>16)throw new IllegalArgumentException("El peso debe ser no negativo, en kg, con hasta tres decimales y 16 cifras enteras.");return p;}
 @Transactional public SesionEntrenamiento guardar(Usuario recibido,Long rutinaId,SesionForm f){
  var c=usuarios.bloquearCliente(recibido.getId()).orElseThrow(()->new AccessDeniedException("No tienes acceso."));activo(c);
  var r=propia(c,rutinaId);var p=planValido(c,rutinaId,f.getSesionPlanId());
  if(f.getFecha()==null||f.getFecha().isAfter(hoy()))throw new IllegalArgumentException("Ingresa una fecha válida que no sea futura.");
  String token=f.getTokenRegistro();try{if(!UUID.fromString(token).toString().equals(token))throw new IllegalArgumentException();}catch(Exception ex){throw new IllegalArgumentException("El formulario no es válido. Abre nuevamente el registro de entrenamiento.");}
  String observaciones=texto(f.getObservaciones());
  var permitidos=ejercicios(c,rutinaId,p.getId()).stream().collect(java.util.stream.Collectors.toMap(EjercicioRutina::getId,e->e));
  List<ResultadoSerie> nuevos=new ArrayList<>();
  StringBuilder firma=new StringBuilder().append(rutinaId).append('|').append(p.getId()).append('|').append(f.getFecha()).append('|').append(Boolean.TRUE.equals(f.getFinalizar())).append('|').append(observaciones.length()).append(':').append(observaciones);
  validarSeriesReales(f,permitidos);
  for(var row:f.getSeries()){
   var x=new ResultadoSerie();x.setEjercicio(permitidos.get(row.getEjercicioId()));x.setNumero(row.getNumero());
   x.setRepeticiones(row.getRepeticiones());x.setPeso(peso(row.getPeso()));x.setObservaciones(texto(row.getObservaciones()));nuevos.add(x);
  }
  nuevos.sort(Comparator.comparing((ResultadoSerie x)->x.getEjercicio().getId()).thenComparingInt(ResultadoSerie::getNumero));
  for(var x:nuevos)firma.append('|').append(x.getEjercicio().getId()).append(':').append(x.getNumero()).append(':').append(x.getRepeticiones()).append(':').append(x.getPeso()==null?"null":x.getPeso().stripTrailingZeros().toPlainString()).append(':').append(x.getObservaciones().length()).append(':').append(x.getObservaciones());
  String huella;try{huella=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(firma.toString().getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}
  if(Boolean.TRUE.equals(f.getFinalizar())&&nuevos.isEmpty())throw new IllegalArgumentException("Registra al menos una serie antes de confirmar el entrenamiento.");
  var existente=sesiones.findByCliente_IdAndTokenRegistro(c.getId(),token);
  if(existente.isPresent()&&huella.equals(existente.get().getHuella()))return existente.get();
  utilizable(c,rutinaId);vigente(c);
  var s=f.getId()==null?new SesionEntrenamiento():propiaSesion(c,f.getId());
  if(existente.isPresent()&&(f.getId()==null||!existente.get().getId().equals(f.getId())))throw new IllegalArgumentException("Este formulario ya fue utilizado; consulta el registro guardado.");
  if(s.getId()!=null&&(!"BORRADOR".equals(s.getEstado())||!s.getRutina().getId().equals(rutinaId)||!token.equals(s.getTokenRegistro())||s.getSesionPlan()==null||!s.getSesionPlan().getId().equals(p.getId())))throw new IllegalArgumentException("Solo puedes continuar un Borrador propio de la misma sesión.");
  s.setCliente(c);s.setRutina(r);s.setSesionPlan(p);s.setTokenRegistro(token);s.setHuella(huella);s.setFecha(f.getFecha());s.setObservaciones(observaciones);s.setRevision(s.getRevision()+1);s.setEstado(Boolean.TRUE.equals(f.getFinalizar())?"COMPLETADO":"BORRADOR");
  // Se mantiene intacto cualquier texto histórico. Los nuevos resultados son filas numéricas.
  if(s.getResultados()==null)s.setResultados("");sesiones.saveAndFlush(s);
  for(var x:nuevos){x.setSesion(s);x.setRevision(s.getRevision());resultados.saveAndFlush(x);}
  movimientos.registrar("ENTRENAMIENTO_"+s.getEstado(),"Sesión #"+s.getId()+", rutina #"+rutinaId);return s;
 }
}
