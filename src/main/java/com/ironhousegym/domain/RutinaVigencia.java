package com.ironhousegym.domain;

import com.ironhousegym.entity.Rutina;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** La publicación más reciente es utilizable; los estados históricos no se reescriben. */
public final class RutinaVigencia {
    private RutinaVigencia() { }
    public static final Comparator<Rutina> ORDEN = Comparator
            .comparing((Rutina r) -> r.getPublicadaEn() != null ? r.getPublicadaEn()
                    : r.getFechaCreacion() != null ? r.getFechaCreacion() : LocalDateTime.MIN)
            .thenComparing(r -> r.getId() == null ? 0L : r.getId());
    public static Optional<Rutina> actual(List<Rutina> rutinas) {
        return rutinas.stream().filter(r -> "PUBLICADA".equals(r.getEstado())).max(ORDEN);
    }
}
