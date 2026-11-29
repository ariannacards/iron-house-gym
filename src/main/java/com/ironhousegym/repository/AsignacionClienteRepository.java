package com.ironhousegym.repository;
import com.ironhousegym.entity.AsignacionCliente;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AsignacionClienteRepository extends JpaRepository<AsignacionCliente,Long> {
    @EntityGraph(attributePaths={"cliente","entrenador"})
    Optional<AsignacionCliente> findByCliente_IdAndFechaHastaIsNull(Long clienteId);
    @EntityGraph(attributePaths={"cliente","entrenador"})
    List<AsignacionCliente> findByEntrenador_IdAndFechaHastaIsNullOrderByIdAsc(Long entrenadorId);
    @Query("select distinct a.cliente.id from AsignacionCliente a")
    List<Long> clientesConHistorial();
}
