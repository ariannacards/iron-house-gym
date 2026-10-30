package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="gym_rutinas")
public class Rutina {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id")
    private Usuario cliente;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id")
    private Usuario entrenador;
    @Column(nullable=false,length=100)
    private String titulo;
    @Column(nullable=false,length=500)
    private String objetivo;
    @Column(length=2000)
    private String evaluacion;
    @Column(length=2000)
    private String programa;
    @Column(nullable=false,length=20)
    private String estado;
    @Column(nullable=false)
    private LocalDateTime fechaCreacion;
    public Long getId(){return id;}
    public void setId(Long value){this.id=value;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario value){this.cliente=value;}
    public Usuario getEntrenador(){return entrenador;}
    public void setEntrenador(Usuario value){this.entrenador=value;}
    public String getTitulo(){return titulo;}
    public void setTitulo(String value){this.titulo=value;}
    public String getObjetivo(){return objetivo;}
    public void setObjetivo(String value){this.objetivo=value;}
    public String getEvaluacion(){return evaluacion;}
    public void setEvaluacion(String value){this.evaluacion=value;}
    public String getPrograma(){return programa;}
    public void setPrograma(String value){this.programa=value;}
    public String getEstado(){return estado;}
    public void setEstado(String value){this.estado=value;}
    public LocalDateTime getFechaCreacion(){return fechaCreacion;}
    public void setFechaCreacion(LocalDateTime value){this.fechaCreacion=value;}
}
