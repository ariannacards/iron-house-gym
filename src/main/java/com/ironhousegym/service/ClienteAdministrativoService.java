package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.dto.ClienteEdicionDTO;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.validation.DatosCliente;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class ClienteAdministrativoService {
 private final UsuarioRepository usuarios;private final MovimientoService movimientos;
 public ClienteAdministrativoService(UsuarioRepository usuarios,MovimientoService movimientos){this.usuarios=usuarios;this.movimientos=movimientos;}
 @Transactional(readOnly=true)
 public Usuario consultar(Long id){return usuarios.findById(id).filter(u->u.getRol()==Rol.CLIENTE).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"No se encontró el cliente."));}
 @Transactional
 public void editar(Long id,ClienteEdicionDTO datos,String correoRecepcion){
  var actor=usuarios.findByCorreo(correoRecepcion).filter(u->u.isActivo()&&u.getRol()==Rol.RECEPCION)
   .orElseThrow(()->new org.springframework.security.access.AccessDeniedException("Solo Recepción puede editar estos datos."));
  String nombre=DatosCliente.nombre(datos.getNombre()),documento=DatosCliente.documento(datos.getDocumento()),correo=DatosCliente.correo(datos.getCorreo());
  com.ironhousegym.domain.DatosPersonalesCliente.validar(datos.getFechaNacimiento(),datos.getCelular(),false);
  var c=usuarios.bloquearCliente(id).filter(u->u.getRol()==Rol.CLIENTE).orElseThrow(()->new IllegalArgumentException("No se encontró el cliente."));
  usuarios.findByDocumentoIgnoreCase(documento).filter(u->!u.getId().equals(id)).ifPresent(u->{throw new IllegalArgumentException("Ya existe un cliente con ese documento.");});
  usuarios.findByCorreoIgnoreCase(correo).filter(u->!u.getId().equals(id)).ifPresent(u->{throw new IllegalArgumentException("Ya existe una cuenta con ese correo.");});
  List<String> campos=new ArrayList<>();if(!Objects.equals(nombre,c.getNombre()))campos.add("nombre");if(!Objects.equals(documento,c.getDocumento()))campos.add("documento");if(!Objects.equals(correo,c.getCorreo()))campos.add("correo");
  if(datos.getFechaNacimiento()!=null && !Objects.equals(datos.getFechaNacimiento(),c.getFechaNacimiento()))campos.add("fecha de nacimiento");
  if(datos.getCelular()!=null && !datos.getCelular().isEmpty() && !Objects.equals(datos.getCelular(),c.getCelular()))campos.add("celular");
  if(campos.isEmpty())return;
  if(datos.getFechaNacimiento()!=null)c.setFechaNacimiento(datos.getFechaNacimiento());
  if(datos.getCelular()!=null && !datos.getCelular().isEmpty())c.setCelular(datos.getCelular());
  c.setNombre(nombre);c.setDocumento(documento);c.setCorreo(correo);usuarios.saveAndFlush(c);
  movimientos.registrarComo(actor.getCorreo(),"CLIENTE_ACTUALIZADO","Cliente "+c.getCodigo()+"; campos: "+String.join(", ",campos));
 }
}
