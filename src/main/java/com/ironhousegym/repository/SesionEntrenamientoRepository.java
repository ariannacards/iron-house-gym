package com.ironhousegym.repository;
import com.ironhousegym.entity.SesionEntrenamiento;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface SesionEntrenamientoRepository extends JpaRepository<SesionEntrenamiento,Long>{
 @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente"})
 List<SesionEntrenamiento> findByCliente_IdOrderByFechaDescIdDesc(Long id);
 @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente"})
 List<SesionEntrenamiento> findByRutina_Entrenador_IdOrderByFechaDescIdDesc(Long id);
 @EntityGraph(attributePaths={"cliente","rutina","rutina.entrenador","rutina.cliente"})
 Optional<SesionEntrenamiento> findById(Long id);
}
