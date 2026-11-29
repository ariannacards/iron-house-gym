package com.ironhousegym.repository;

import com.ironhousegym.entity.TipoMembresiaCatalogo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TipoMembresiaCatalogoRepository
        extends JpaRepository<TipoMembresiaCatalogo, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<TipoMembresiaCatalogo> {

    List<TipoMembresiaCatalogo> findAllByOrderByIdAsc();

    Optional<TipoMembresiaCatalogo> findByNombreIgnoreCase(String nombre);

    List<TipoMembresiaCatalogo> findByActivoTrueOrderByIdAsc();
}