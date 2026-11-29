package com.ironhousegym.repository;

import com.ironhousegym.entity.EstadoSolicitudBaja;
import com.ironhousegym.entity.SolicitudBaja;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SolicitudBajaRepository extends JpaRepository<SolicitudBaja, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<SolicitudBaja> {
        @Override @org.springframework.data.jpa.repository.EntityGraph(attributePaths={"membresia","membresia.cliente","membresia.tipoCatalogo","registradaPor","decididaPor"})
        org.springframework.data.domain.Page<SolicitudBaja> findAll(org.springframework.data.jpa.domain.Specification<SolicitudBaja> filtro, org.springframework.data.domain.Pageable pagina);


    @EntityGraph(attributePaths={"membresia","membresia.cliente"})
    List<SolicitudBaja> findByMembresia_Cliente_IdOrderByIdDesc(Long clienteId);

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
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SolicitudBaja s where s.id = :id")
    Optional<SolicitudBaja> bloquearParaAprobar(@Param("id") Long id);

    @Query(value = "select nextval(pg_get_serial_sequence('public.solicitudes_baja', 'id'))", nativeQuery = true)
    Long siguienteNumeroCodigo();

    @Query(value = "select exists(select 1 from solicitudes_baja where codigo = :codigo)", nativeQuery = true)
    boolean existsByCodigo(@Param("codigo") String codigo);

    @Query(value = """
            select s.id as id, s.codigo as codigo, s.estado as "estadoOriginal", s.motivo as motivo,
                   m.codigo as "membresiaCodigo", c.nombre as "clienteNombre",
                   r.nombre as "registradaPor", d.nombre as "decididaPor",
                   s.fecha_registro as "fechaRegistro", s.fecha_decision as "fechaDecision"
            from solicitudes_baja s join membresias m on m.id = s.membresia_id
            join usuarios c on c.id = m.cliente_id
            join usuarios r on r.id = s.registrada_por
            left join usuarios d on d.id = s.decidida_por
            where s.estado = 'RECHAZADA' order by s.id desc
            """, nativeQuery = true)
    List<com.ironhousegym.dto.SolicitudBajaHistorica> consultarHistoricas();

}
