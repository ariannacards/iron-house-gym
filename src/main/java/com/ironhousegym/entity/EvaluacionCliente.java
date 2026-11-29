package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="gym_evaluaciones")
public class EvaluacionCliente {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id") private Usuario cliente;
 public Usuario getCliente(){return cliente;}
 public void setCliente(Usuario v){cliente=v;}
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="entrenador_id") private Usuario entrenador;
 public Usuario getEntrenador(){return entrenador;}
 public void setEntrenador(Usuario v){entrenador=v;}
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="anterior_id") private EvaluacionCliente anterior;
 public EvaluacionCliente getAnterior(){return anterior;}
 public void setAnterior(EvaluacionCliente v){anterior=v;}
 @Column(nullable=false,length=500) private String objetivos;
 public String getObjetivos(){return objetivos;}
 public void setObjetivos(String v){objetivos=v;}
 @Column(nullable=false,length=1000) private String experiencia;
 public String getExperiencia(){return experiencia;}
 public void setExperiencia(String v){experiencia=v;}
 @Column(nullable=false,length=2000) private String observaciones;
 public String getObservaciones(){return observaciones;}
 public void setObservaciones(String v){observaciones=v;}
 @Column(name="clave_contenido",nullable=false,length=64) private String claveContenido;
 public String getClaveContenido(){return claveContenido;}
 public void setClaveContenido(String v){claveContenido=v;}
 @Column(name="fecha_creacion",nullable=false) private LocalDateTime fechaCreacion;
 public LocalDateTime getFechaCreacion(){return fechaCreacion;}
 public void setFechaCreacion(LocalDateTime v){fechaCreacion=v;}
}
