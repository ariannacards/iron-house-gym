package com.ironhousegym.service;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional(readOnly=true)
public class ResumenClienteService {
 private final SesionEntrenamientoRepository sesiones;private final BitacoraClienteService bitacora;private final UsuarioRepository usuarios;
 public ResumenClienteService(SesionEntrenamientoRepository s,BitacoraClienteService b,UsuarioRepository u){sesiones=s;bitacora=b;usuarios=u;}
 private void validarCliente(Usuario c){usuarios.findById(c.getId()).filter(u->u.isActivo()&&u.getRol()==Rol.CLIENTE).orElseThrow(()->new org.springframework.security.access.AccessDeniedException("No tienes acceso a esta consulta."));}
 public com.ironhousegym.dto.PanelInicioDTO.EntrenamientoResumen ultimo(Usuario c,LocalDate desde,LocalDate hasta){
  validarCliente(c);
  return sesiones.findByCliente_IdOrderByFechaDescIdDesc(c.getId()).stream()
   .filter(s->"COMPLETADO".equals(s.getEstado())&&!s.getFecha().isBefore(desde)&&!s.getFecha().isAfter(hasta))
   .findFirst().map(s->new com.ironhousegym.dto.PanelInicioDTO.EntrenamientoResumen(s.getId(),s.getFecha(),s.getRutina().getTitulo(),s.getSesionPlan()==null?null:s.getSesionPlan().getNombre())).orElse(null);
 }
 public record Punto(LocalDate fecha,Long ejercicioId,String ejercicio,int series,long repeticiones,BigDecimal pesoMaximo){}
 public List<com.ironhousegym.dto.PanelInicioDTO.EntrenamientoResumen> entrenamientos(Usuario c,LocalDate desde,LocalDate hasta){
  validarCliente(c);
  return sesiones.findByCliente_IdOrderByFechaDescIdDesc(c.getId()).stream().filter(s->"COMPLETADO".equals(s.getEstado())&&!s.getFecha().isBefore(desde)&&!s.getFecha().isAfter(hasta))
   .map(s->new com.ironhousegym.dto.PanelInicioDTO.EntrenamientoResumen(s.getId(),s.getFecha(),s.getRutina().getTitulo(),s.getSesionPlan()==null?null:s.getSesionPlan().getNombre())).toList();
 }
 public record Comparacion(Long ejercicioId,String ejercicio,Punto inicial,Punto ultimo){}
 public record Resumen(LocalDate desde,LocalDate hasta,long sesiones,long ejercicios,long series,long repeticiones,List<Punto> puntos,boolean evolucionDisponible){
  public List<Comparacion> comparaciones(){
   Map<Long,List<Punto>> grupos=new LinkedHashMap<>();
   puntos.forEach(p->grupos.computeIfAbsent(p.ejercicioId(),id->new ArrayList<>()).add(p));
   List<Comparacion> salida=new ArrayList<>();
   grupos.forEach((id,lista)->{
    var ordenados=lista.stream().sorted(Comparator.comparing(Punto::fecha)).toList();
    var primero=ordenados.getFirst();var ultimo=ordenados.getLast();
    if(!primero.fecha().equals(ultimo.fecha()))salida.add(new Comparacion(id,ultimo.ejercicio(),primero,ultimo));
   });
   return List.copyOf(salida);
  }
 }
 public Resumen calcular(Usuario c,LocalDate desde,LocalDate hasta){
  validarCliente(c);
  if(desde==null||hasta==null||hasta.isBefore(desde))throw new IllegalArgumentException("El período debe tener fechas válidas y el fin no puede ser anterior al inicio.");
  var propias=sesiones.findByCliente_IdOrderByFechaDescIdDesc(c.getId()).stream().filter(s->"COMPLETADO".equals(s.getEstado())&&!s.getFecha().isBefore(desde)&&!s.getFecha().isAfter(hasta)).toList();
  record Clave(LocalDate fecha,Long id){}
  Map<Clave,List<ResultadoSerie>> grupos=new LinkedHashMap<>();Set<Long> distintos=new HashSet<>();long count=0,reps=0;
  for(var s:propias)for(var row:bitacora.detalle(s)){var e=row.getEjercicio();Long id=e.getCatalogo()!=null?e.getCatalogo().getId():-e.getId();distintos.add(id);grupos.computeIfAbsent(new Clave(s.getFecha(),id),k->new ArrayList<>()).add(row);count++;reps+=row.getRepeticiones();}
  List<Punto> puntos=new ArrayList<>();
  grupos.forEach((key,rows)->puntos.add(new Punto(key.fecha(),key.id(),rows.getFirst().getEjercicio().getNombre(),rows.size(),rows.stream().mapToLong(ResultadoSerie::getRepeticiones).sum(),rows.stream().map(ResultadoSerie::getPeso).filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(null))));
  puntos.sort(Comparator.comparing(Punto::fecha).thenComparing(Punto::ejercicioId));
  boolean evolucion=puntos.stream().anyMatch(p->puntos.stream().anyMatch(q->q.ejercicioId().equals(p.ejercicioId())&&!q.fecha().equals(p.fecha())));
  return new Resumen(desde,hasta,propias.size(),distintos.size(),count,reps,List.copyOf(puntos),evolucion);
 }
 public List<SesionEntrenamiento> mes(Usuario c,YearMonth mes){validarCliente(c);return sesiones.findByCliente_IdOrderByFechaDescIdDesc(c.getId()).stream().filter(s->"COMPLETADO".equals(s.getEstado())&&YearMonth.from(s.getFecha()).equals(mes)).toList();}
 public record Dia(LocalDate fecha,boolean enMes,List<SesionEntrenamiento> sesiones){}
 public List<Dia> calendario(Usuario c,YearMonth mes){var registros=mes(c,mes);LocalDate inicio=mes.atDay(1).minusDays(mes.atDay(1).getDayOfWeek().getValue()-1);List<Dia> dias=new ArrayList<>();for(int i=0;i<42;i++){LocalDate fecha=inicio.plusDays(i);dias.add(new Dia(fecha,YearMonth.from(fecha).equals(mes),registros.stream().filter(s->s.getFecha().equals(fecha)).toList()));}return dias;}
}
