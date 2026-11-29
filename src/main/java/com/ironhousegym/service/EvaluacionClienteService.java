package com.ironhousegym.service;
import com.ironhousegym.dto.EvaluacionForm;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.LocalDateTime;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import static com.ironhousegym.validation.DatosEntrenamiento.*;

@Service @Transactional(readOnly=true)
public class EvaluacionClienteService {
 private final EvaluacionClienteRepository evaluaciones;
 private final UsuarioRepository usuarios;
 private final AsignacionEntrenadorService asignaciones;
 private final MovimientoService movimientos;
 public EvaluacionClienteService(EvaluacionClienteRepository evaluaciones,UsuarioRepository usuarios,AsignacionEntrenadorService asignaciones,MovimientoService movimientos){this.evaluaciones=evaluaciones;this.usuarios=usuarios;this.asignaciones=asignaciones;this.movimientos=movimientos;}
 public List<EvaluacionCliente> listar(Long cliente,String correo){var actor=asignaciones.actor(correo);asignaciones.clienteAsignado(actor,cliente);return evaluaciones.findByCliente_IdOrderByIdDesc(cliente);}
 public String objetivosActuales(Long cliente,String correo){var actor=asignaciones.actor(correo);asignaciones.clienteAsignado(actor,cliente);return evaluaciones.findFirstByCliente_IdOrderByIdDesc(cliente).map(EvaluacionCliente::getObjetivos).orElse("Evaluación pendiente");}
 public EvaluacionCliente autorizada(Long id,Long cliente,Usuario actor){
  asignaciones.clienteAsignado(actor,cliente);
  var e=evaluaciones.findById(id==null?-1L:id).orElseThrow(()->new IllegalArgumentException("Selecciona una evaluación registrada."));
  if(!e.getCliente().getId().equals(cliente))throw new AccessDeniedException("No tienes acceso a esa evaluación.");
  return e;
 }
 @Transactional
 public EvaluacionCliente guardar(Long clienteId,EvaluacionForm f,String correo){
  var actor=asignaciones.actor(correo);
  usuarios.bloquearCliente(clienteId).orElseThrow(()->new IllegalArgumentException("No se encontró el cliente."));
  var cliente=asignaciones.clienteAsignado(actor,clienteId);
  String objetivo=texto(f.getObjetivos(),500,true,"objetivos"),experiencia=texto(f.getExperiencia(),1000,true,"experiencia"),observaciones=texto(f.getObservaciones(),2000,false,"observaciones");
  EvaluacionCliente anterior=f.getId()==null?null:autorizada(f.getId(),clienteId,actor);
  String firma;
  try{firma=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((String.valueOf(f.getId())+"\u0000"+objetivo+"\u0000"+experiencia+"\u0000"+observaciones).getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
  var existente=evaluaciones.findByCliente_IdAndEntrenador_IdAndClaveContenido(clienteId,actor.getId(),firma);
  if(existente.isPresent())return existente.get();
  if(anterior!=null&&anterior.getObjetivos().equals(objetivo)&&anterior.getExperiencia().equals(experiencia)&&anterior.getObservaciones().equals(observaciones))return anterior;
  var e=new EvaluacionCliente();e.setCliente(cliente);e.setEntrenador(actor);e.setAnterior(anterior);e.setObjetivos(objetivo);e.setExperiencia(experiencia);e.setObservaciones(observaciones);e.setClaveContenido(firma);e.setFechaCreacion(LocalDateTime.now());
  evaluaciones.saveAndFlush(e);movimientos.registrarComo(actor.getCorreo(),anterior==null?"EVALUACION_REGISTRADA":"EVALUACION_VERSIONADA","Evaluación #"+e.getId()+"; cliente #"+clienteId);return e;
 }
}
