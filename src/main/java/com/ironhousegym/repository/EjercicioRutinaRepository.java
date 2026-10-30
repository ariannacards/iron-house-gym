package com.ironhousegym.repository;
import com.ironhousegym.entity.EjercicioRutina;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EjercicioRutinaRepository extends JpaRepository<EjercicioRutina,Long>{
 List<EjercicioRutina> findByRutina_IdOrderByIdAsc(Long id);
 void deleteByRutina_Id(Long id);
}
