package com.ironhousegym.repository;
import com.ironhousegym.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EvaluacionClienteRepository extends JpaRepository<EvaluacionCliente,Long>{
 @org.springframework.data.jpa.repository.EntityGraph(attributePaths={"cliente","entrenador"})
 List<EvaluacionCliente> findByCliente_IdOrderByIdDesc(Long cliente);
 List<EvaluacionCliente> findByCliente_IdAndEntrenador_IdOrderByIdDesc(Long cliente,Long entrenador);
 Optional<EvaluacionCliente> findByCliente_IdAndEntrenador_IdAndClaveContenido(Long cliente,Long entrenador,String clave);
 Optional<EvaluacionCliente> findFirstByCliente_IdOrderByIdDesc(Long cliente);
}
