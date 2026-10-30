package com.ironhousegym.repository;

import com.ironhousegym.entity.EstadoSolicitudBaja;
import com.ironhousegym.entity.SolicitudBaja;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SolicitudBajaRepository extends JpaRepository<SolicitudBaja, Long> {

    @EntityGraph(attributePaths = {
            "membresia", "membresia.cliente", "membresia.tipoCatalogo", "registradaPor", "decididaPor"
    })
    List<SolicitudBaja> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {
            "membresia", "membresia.cliente", "membresia.tipoCatalogo", "registradaPor", "decididaPor"
    })
    @Query("SELECT s FROM SolicitudBaja s WHERE s.id = :id")
    Optional<SolicitudBaja> buscarConDetallesPorId(@Param("id") Long id);

    boolean existsByMembresia_IdAndEstado(Long membresiaId, EstadoSolicitudBaja estado);
}
