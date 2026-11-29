package com.ironhousegym.repository;
import com.ironhousegym.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SesionPlanificadaRepository extends JpaRepository<SesionPlanificada,Long>{
 List<SesionPlanificada> findByRutina_IdAndVersionOrderByOrdenAsc(Long rutina,int version);
}
