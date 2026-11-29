
package com.ironhousegym.repository;

import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.entity.EstadoMembresia;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembresiaRepository
                extends JpaRepository<Membresia, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Membresia> {
        @Override @org.springframework.data.jpa.repository.EntityGraph(attributePaths={"cliente","entrenador","tipoCatalogo"})
        org.springframework.data.domain.Page<Membresia> findAll(org.springframework.data.jpa.domain.Specification<Membresia> filtro, org.springframework.data.domain.Pageable pagina);


        List<Membresia> findByTipoCatalogo_Id(Long tipoId);

        @EntityGraph(attributePaths={"cliente","entrenador","tipoCatalogo"})
        List<Membresia> findByCliente_IdOrderByIdDesc(Long clienteId);

        @EntityGraph(attributePaths={"cliente","entrenador","tipoCatalogo"})
        @org.springframework.data.jpa.repository.Query("select m from Membresia m where m.id = :id")
        Optional<Membresia> buscarConDetalles(@org.springframework.data.repository.query.Param("id") Long id);
        Optional<Membresia> findByCodigo(String codigo);

        boolean existsByCodigo(String codigo);

        @EntityGraph(attributePaths = {
                        "cliente",
                        "entrenador",
                        "tipoCatalogo"
        })
        List<Membresia> findAllByOrderByIdDesc();

        List<Membresia> findByCliente_NombreContainingIgnoreCase(
                        String nombre);

        List<Membresia> findByTipo(TipoMembresia tipo);

        List<Membresia> findByEstado(EstadoMembresia estado);
        @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
        @org.springframework.data.jpa.repository.Query("select m from Membresia m where m.id = :id")
        Optional<Membresia> bloquearParaBaja(@org.springframework.data.repository.query.Param("id") Long id);

        @org.springframework.data.jpa.repository.Query(value="select nextval(pg_get_serial_sequence('public.membresias','id'))",nativeQuery=true)
        Long siguienteNumeroCodigo();

}
