package com.ironhousegym.service;
import com.ironhousegym.entity.*;import com.ironhousegym.repository.*;
import java.time.LocalDate;import java.util.List;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
@Service @Transactional(readOnly=true)
public class AsignacionEntrenadorService {
 private final UsuarioRepository usuarios;private final MembresiaRepository membresias;private final AsignacionClienteRepository historial;
 public AsignacionEntrenadorService(UsuarioRepository usuarios,MembresiaRepository membresias,AsignacionClienteRepository historial){this.usuarios=usuarios;this.membresias=membresias;this.historial=historial;}
 public Usuario actor(String correo){return usuarios.findByCorreo(correo).filter(u->u.isActivo()&&u.getRol()==Rol.ENTRENADOR).orElseThrow(()->new AccessDeniedException("Solo un Entrenador activo puede realizar esta operación."));}
 public List<Membresia> asignaciones(Usuario recibido){
  var e=actor(recibido.getCorreo());var gestionados=new java.util.HashSet<>(historial.clientesConHistorial());
  var actuales=historial.findByEntrenador_IdAndFechaHastaIsNullOrderByIdAsc(e.getId()).stream().map(a->a.getCliente().getId()).collect(java.util.stream.Collectors.toSet());
  var hoy=com.ironhousegym.domain.FechaInicioMembresia.hoy();
  return membresias.findAllByOrderByIdDesc().stream().filter(m->m.getEntrenador().getId().equals(e.getId())&&m.getCliente().isActivo()&&m.getEstado()==EstadoMembresia.VIGENTE&&!m.getFechaInicio().isAfter(hoy)&&!m.getFechaVencimiento().isBefore(hoy)&&(!gestionados.contains(m.getCliente().getId())||actuales.contains(m.getCliente().getId()))).toList();
 }
 public List<Usuario> clientesAsignados(Usuario recibido){
  var e=actor(recibido.getCorreo());var clientes=new java.util.LinkedHashMap<Long,Usuario>();
  for(var a:historial.findByEntrenador_IdAndFechaHastaIsNullOrderByIdAsc(e.getId()))if(a.getCliente().isActivo())clientes.put(a.getCliente().getId(),a.getCliente());
  for(var m:asignaciones(e))clientes.putIfAbsent(m.getCliente().getId(),m.getCliente());
  return List.copyOf(clientes.values());
 }
 public Usuario clienteAsignado(Usuario entrenador,Long id){return clientesAsignados(entrenador).stream().filter(c->c.getId().equals(id)).findFirst().orElseThrow(()->new AccessDeniedException("No tienes asignado este cliente."));}
}
