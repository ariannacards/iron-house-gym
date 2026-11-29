package com.ironhousegym.repository;
import com.ironhousegym.entity.ResultadoSerie;
import java.util.List;
import org.springframework.data.jpa.repository.*;
public interface ResultadoSerieRepository extends JpaRepository<ResultadoSerie,Long> {
 @EntityGraph(attributePaths={"ejercicio","ejercicio.catalogo","sesion"})
 List<ResultadoSerie> findBySesion_IdAndRevisionOrderByEjercicio_IdAscNumeroAsc(Long id,int revision);
}
