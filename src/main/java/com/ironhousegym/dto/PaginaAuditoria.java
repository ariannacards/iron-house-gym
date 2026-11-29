package com.ironhousegym.dto;
import com.ironhousegym.entity.Movimiento;
import org.springframework.data.domain.Page;

/** El ancla mantiene el conjunto estable frente a nuevos movimientos entre páginas. */
public record PaginaAuditoria(Page<Movimiento> pagina, long hastaId) { }
