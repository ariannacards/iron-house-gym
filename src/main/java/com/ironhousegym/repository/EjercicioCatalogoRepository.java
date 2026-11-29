package com.ironhousegym.repository;
import com.ironhousegym.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EjercicioCatalogoRepository extends JpaRepository<EjercicioCatalogo,Long>{
 Optional<EjercicioCatalogo> findByNombreClave(String clave);
 List<EjercicioCatalogo> findAllByOrderByNombreAsc();
}
