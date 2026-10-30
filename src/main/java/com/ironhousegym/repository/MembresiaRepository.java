
package com.ironhousegym.repository;

import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.entity.EstadoMembresia;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembresiaRepository
                extends JpaRepository<Membresia, Long> {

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
}
