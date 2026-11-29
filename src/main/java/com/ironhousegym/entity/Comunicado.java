package com.ironhousegym.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "comunicados")
public class Comunicado {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120) private String titulo;
    @Column(nullable = false, columnDefinition = "text") private String contenido;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false) private Usuario autor;
    @Column(name = "fecha_publicacion", nullable = false) private LocalDateTime fechaPublicacion;
    @Column(name = "fecha_referencia") private LocalDate fechaReferencia;
    @Column(name = "actualizado_en", nullable = false) private LocalDateTime actualizadoEn;
    @Column(name = "retirado_en") private LocalDateTime retiradoEn;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private EstadoComunicado estado;

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String value) { titulo = value; }
    public String getContenido() { return contenido; }
    public void setContenido(String value) { contenido = value; }
    public Usuario getAutor() { return autor; }
    public void setAutor(Usuario value) { autor = value; }
    public LocalDateTime getFechaPublicacion() { return fechaPublicacion; }
    public void setFechaPublicacion(LocalDateTime value) { fechaPublicacion = value; }
    public LocalDate getFechaReferencia() { return fechaReferencia; }
    public void setFechaReferencia(LocalDate value) { fechaReferencia = value; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime value) { actualizadoEn = value; }
    public LocalDateTime getRetiradoEn() { return retiradoEn; }
    public void setRetiradoEn(LocalDateTime value) { retiradoEn = value; }
    public EstadoComunicado getEstado() { return estado; }
    public void setEstado(EstadoComunicado value) { estado = value; }
}
