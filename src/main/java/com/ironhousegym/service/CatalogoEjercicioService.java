package com.ironhousegym.service;
import com.ironhousegym.dto.CatalogoEjercicioForm;
import com.ironhousegym.entity.EjercicioCatalogo;
import com.ironhousegym.repository.EjercicioCatalogoRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.ironhousegym.validation.DatosEntrenamiento.*;

@Service @Transactional(readOnly=true)
public class CatalogoEjercicioService {
 private final EjercicioCatalogoRepository catalogo;
 private final AsignacionEntrenadorService asignaciones;
 private final MovimientoService movimientos;
 public CatalogoEjercicioService(EjercicioCatalogoRepository catalogo,AsignacionEntrenadorService asignaciones,MovimientoService movimientos){this.catalogo=catalogo;this.asignaciones=asignaciones;this.movimientos=movimientos;}
 public List<EjercicioCatalogo> buscar(String termino,String correo){asignaciones.actor(correo);String q=clave(texto(termino,100,false,"búsqueda"));return catalogo.findAllByOrderByNombreAsc().stream().filter(e->q.isEmpty()||e.getNombreClave().contains(q)).toList();}
 public CatalogoEjercicioForm formulario(Long id,String correo){
  asignaciones.actor(correo);var e=catalogo.findById(id).orElseThrow(()->new IllegalArgumentException("No se encontró el ejercicio."));
  var f=new CatalogoEjercicioForm();f.setNombre(e.getNombre());f.setDescripcion(e.getDescripcion());f.setInstrucciones(e.getInstrucciones());f.setImagenUrl(e.getImagenUrl());return f;
 }
 @Transactional
 public EjercicioCatalogo actualizar(Long id,CatalogoEjercicioForm f,String correo){
  var actor=asignaciones.actor(correo);var e=catalogo.findById(id).orElseThrow(()->new IllegalArgumentException("No se encontró el ejercicio."));
  String nombre=texto(f.getNombre(),100,true,"nombre del ejercicio"),normal=clave(nombre);
  if(normal.isBlank())throw new IllegalArgumentException("El nombre debe contener letras o números.");
  catalogo.findByNombreClave(normal).filter(otro->!otro.getId().equals(id)).ifPresent(otro->{throw new IllegalArgumentException("Ese ejercicio ya existe. Usa un nombre que lo distinga.");});
  String descripcion=texto(f.getDescripcion(),2000,true,"descripción"),instrucciones=texto(f.getInstrucciones(),2000,true,"instrucciones generales"),url=imagen(f.getImagenUrl());
  e.setNombre(nombre);e.setNombreClave(normal);e.setDescripcion(descripcion);e.setInstrucciones(instrucciones);e.setImagenUrl(url);
  catalogo.saveAndFlush(e);movimientos.registrarComo(actor.getCorreo(),"EJERCICIO_CATALOGO_ACTUALIZADO","Ejercicio #"+id);return e;
 }
 @Transactional
 public EjercicioCatalogo registrar(CatalogoEjercicioForm f,String correo){
  var actor=asignaciones.actor(correo);
  String nombre=texto(f.getNombre(),100,true,"nombre del ejercicio"),normal=clave(nombre);
  if(normal.isBlank())throw new IllegalArgumentException("El nombre debe contener letras o números.");
  if(catalogo.findByNombreClave(normal).isPresent())throw new IllegalArgumentException("Ese ejercicio ya existe. Búscalo y selecciónalo del catálogo.");
  var e=new EjercicioCatalogo();e.setNombre(nombre);e.setNombreClave(normal);
  e.setDescripcion(texto(f.getDescripcion(),2000,true,"descripción"));
  e.setInstrucciones(texto(f.getInstrucciones(),2000,true,"instrucciones generales"));
  e.setImagenUrl(imagen(f.getImagenUrl()));e.setCreadoPor(actor);e.setFechaCreacion(LocalDateTime.now());
  catalogo.saveAndFlush(e);movimientos.registrarComo(actor.getCorreo(),"EJERCICIO_CATALOGO_REGISTRADO","Ejercicio #"+e.getId());return e;
 }
}
