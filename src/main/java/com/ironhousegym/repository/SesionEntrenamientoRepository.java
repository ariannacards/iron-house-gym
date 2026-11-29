package com.ironhousegym.repository;
import com.ironhousegym.entity.SesionEntrenamiento;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface SesionEntrenamientoRepository extends JpaRepository<SesionEntrenamiento,Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<SesionEntrenamiento>{
 @Override @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente","sesionPlan"})
 org.springframework.data.domain.Page<SesionEntrenamiento> findAll(org.springframework.data.jpa.domain.Specification<SesionEntrenamiento> filtro,org.springframework.data.domain.Pageable pagina);
 Optional<SesionEntrenamiento> findFirstByCliente_IdAndRutina_IdAndSesionPlan_IdAndEstadoOrderByIdDesc(Long cliente,Long rutina,Long plan,String estado);
 Optional<SesionEntrenamiento> findByCliente_IdAndTokenRegistro(Long cliente,String token);
 @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente","sesionPlan"})
 List<SesionEntrenamiento> findByCliente_IdOrderByFechaDescIdDesc(Long id);
 @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente","sesionPlan"})
 List<SesionEntrenamiento> findByRutina_Entrenador_IdOrderByFechaDescIdDesc(Long id);
 @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente","sesionPlan"})
 Optional<SesionEntrenamiento> findById(Long id);
 @org.springframework.data.jpa.repository.EntityGraph(attributePaths={"cliente","rutina","rutina.cliente","rutina.entrenador","sesionPlan"})
 java.util.List<SesionEntrenamiento> findByEstadoOrderByFechaDescIdDesc(String estado);
}
