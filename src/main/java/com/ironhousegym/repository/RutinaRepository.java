package com.ironhousegym.repository;
import com.ironhousegym.entity.Rutina;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface RutinaRepository extends JpaRepository<Rutina,Long>{
 @EntityGraph(attributePaths={"cliente","entrenador"})
 List<Rutina> findByEntrenador_IdOrderByIdDesc(Long id);
 @EntityGraph(attributePaths={"cliente","entrenador"})
 List<Rutina> findByCliente_IdAndEstadoOrderByIdDesc(Long id,String estado);
 @EntityGraph(attributePaths={"cliente","entrenador"})
 Optional<Rutina> findById(Long id);
}
