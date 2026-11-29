package com.ironhousegym.service;

import com.ironhousegym.entity.TipoMembresiaCatalogo;
import com.ironhousegym.repository.TipoMembresiaCatalogoRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TipoMembresiaService {
    private final TipoMembresiaCatalogoRepository repository;
    private final MovimientoService movimientos;
    private final com.ironhousegym.repository.MembresiaRepository membresias;

    public TipoMembresiaService(TipoMembresiaCatalogoRepository repository,
            MovimientoService movimientos, com.ironhousegym.repository.MembresiaRepository membresias) {
        this.repository = repository;
        this.movimientos = movimientos;
        this.membresias = membresias;
    }

    public List<TipoMembresiaCatalogo> listar(String buscar) {
        String termino = buscar.trim().toLowerCase(Locale.ROOT);
        return repository.findAllByOrderByIdAsc().stream()
                .filter(t -> t.getNombre().toLowerCase(Locale.ROOT).contains(termino)).toList();
    }

    @Transactional
    public void guardar(TipoMembresiaCatalogo datos) {
        if (datos.getNombre() == null || datos.getNombre().isBlank()
                || datos.getNombre().trim().length() > 80) {
            throw new IllegalArgumentException("Ingresa un nombre de hasta 80 caracteres.");
        }
        if (datos.getDuracionDias() == null || datos.getDuracionDias() < 1
                || datos.getDuracionDias() > 3650) {
            throw new IllegalArgumentException("La duración debe estar entre 1 y 3650 días.");
        }
        if (datos.getPrecio() == null || datos.getPrecio().signum() <= 0
                || datos.getPrecio().compareTo(new BigDecimal("99999999.99")) > 0
                || datos.getPrecio().stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Ingresa un precio válido con hasta dos decimales.");
        }
        if (datos.getDescripcion() != null && datos.getDescripcion().length() > 255) {
            throw new IllegalArgumentException("La descripción admite hasta 255 caracteres.");
        }

        String nombre = datos.getNombre().trim();
        repository.findByNombreIgnoreCase(nombre).ifPresent(tipo -> {
            if (!tipo.getId().equals(datos.getId())) {
                throw new IllegalArgumentException("Ya existe un tipo con ese nombre.");
            }
        });
        boolean nuevo = datos.getId() == null;
        var tipo = nuevo ? new TipoMembresiaCatalogo()
                : repository.findById(datos.getId())
                        .orElseThrow(() -> new IllegalArgumentException("El tipo no existe."));
        if (!nuevo) {
            for (var contratada : membresias.findByTipoCatalogo_Id(tipo.getId())) {
                contratada.conservarCondiciones("CONSERVADO_ANTES_EDICION_PLAN");
                membresias.save(contratada);
            }
        }
        tipo.setNombre(nombre);
        tipo.setPrecio(datos.getPrecio());
        tipo.setDuracionDias(datos.getDuracionDias());
        tipo.setDescripcion(datos.getDescripcion());
        tipo.setActivo(datos.getActivo() == null
                ? (nuevo || Boolean.TRUE.equals(tipo.getActivo())) : datos.getActivo());
        repository.saveAndFlush(tipo);
        movimientos.registrar(nuevo ? "TIPO_CREADO" : "TIPO_EDITADO",
                "Tipo #" + tipo.getId() + ": " + nombre);
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        var tipo = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El tipo no existe."));
        tipo.setActivo(activo);
        repository.save(tipo);
        movimientos.registrar(activo ? "TIPO_ACTIVADO" : "TIPO_DESACTIVADO",
                "Tipo #" + id + ": " + tipo.getNombre());
    }
}
