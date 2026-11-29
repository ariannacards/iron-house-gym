package com.ironhousegym.repository;

import com.ironhousegym.entity.Comunicado;
import com.ironhousegym.entity.EstadoComunicado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ComunicadoRepository extends JpaRepository<Comunicado, Long> {
    @EntityGraph(attributePaths = "autor")
    Page<Comunicado> findAllByOrderByFechaPublicacionDescIdDesc(Pageable page);
    @EntityGraph(attributePaths = "autor")
    Page<Comunicado> findByEstadoOrderByFechaPublicacionDescIdDesc(EstadoComunicado estado, Pageable page);
    @Override @EntityGraph(attributePaths = "autor")
    Optional<Comunicado> findById(Long id);
}
