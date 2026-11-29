package com.ironhousegym.repository;
import com.ironhousegym.entity.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MovimientoRepository extends JpaRepository<Movimiento,Long>{
 @org.springframework.data.jpa.repository.Query("""
  select m from Movimiento m
  where (lower(m.actor) like :patron escape '!' or lower(m.accion) like :patron escape '!' or lower(m.detalle) like :patron escape '!')
    and (cast(:desde as timestamp) is null or m.fecha >= :desde)
    and (cast(:hasta as timestamp) is null or m.fecha < :hasta)
    and m.id <= :hastaId and m.accion in :acciones
  order by m.id desc
  """)
 org.springframework.data.domain.Page<Movimiento> buscarHistoricoPorAcciones(
  @org.springframework.data.repository.query.Param("patron") String patron,
  @org.springframework.data.repository.query.Param("desde") java.time.LocalDateTime desde,
  @org.springframework.data.repository.query.Param("hasta") java.time.LocalDateTime hasta,
  @org.springframework.data.repository.query.Param("hastaId") long hastaId,
  @org.springframework.data.repository.query.Param("acciones") List<String> acciones,
  org.springframework.data.domain.Pageable pagina);
 List<Movimiento> findTop100ByOrderByIdDesc();
 @org.springframework.data.jpa.repository.Query("select coalesce(max(m.id),0) from Movimiento m")
 long ultimoId();
 @org.springframework.data.jpa.repository.Query("""
  select m from Movimiento m
  where (lower(m.actor) like :patron escape '!' or lower(m.accion) like :patron escape '!' or lower(m.detalle) like :patron escape '!')
    and (cast(:desde as timestamp) is null or m.fecha >= :desde)
    and (cast(:hasta as timestamp) is null or m.fecha < :hasta)
    and m.id <= :hastaId
  order by m.id desc
  """)
 org.springframework.data.domain.Page<Movimiento> buscarHistorico(
  @org.springframework.data.repository.query.Param("patron") String patron,
  @org.springframework.data.repository.query.Param("desde") java.time.LocalDateTime desde,
  @org.springframework.data.repository.query.Param("hasta") java.time.LocalDateTime hasta,
  @org.springframework.data.repository.query.Param("hastaId") long hastaId,
  org.springframework.data.domain.Pageable pagina);
}
