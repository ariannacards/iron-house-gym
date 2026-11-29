package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="gym_asignaciones_entrenador")
public class AsignacionCliente {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id") private Usuario cliente;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id") private Usuario entrenador;
    @Column(nullable=false,length=150) private String actor;
    @Column(name="fecha_desde",nullable=false) private LocalDateTime fechaDesde;
    @Column(name="fecha_hasta") private LocalDateTime fechaHasta;
    public Long getId(){return id;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario value){cliente=value;}
    public Usuario getEntrenador(){return entrenador;}
    public void setEntrenador(Usuario value){entrenador=value;}
    public String getActor(){return actor;}
    public void setActor(String value){actor=value;}
    public LocalDateTime getFechaDesde(){return fechaDesde;}
    public void setFechaDesde(LocalDateTime value){fechaDesde=value;}
    public LocalDateTime getFechaHasta(){return fechaHasta;}
    public void setFechaHasta(LocalDateTime value){fechaHasta=value;}
}
