package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="gym_catalogo_ejercicios")
public class EjercicioCatalogo {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 @Column(nullable=false,length=100) private String nombre;
 public String getNombre(){return nombre;}
 public void setNombre(String v){nombre=v;}
 @Column(name="nombre_clave",nullable=false,length=100,unique=true) private String nombreClave;
 public String getNombreClave(){return nombreClave;}
 public void setNombreClave(String v){nombreClave=v;}
 @Column(nullable=false,length=2000) private String descripcion;
 public String getDescripcion(){return descripcion;}
 public void setDescripcion(String v){descripcion=v;}
 @Column(nullable=false,length=2000) private String instrucciones;
 public String getInstrucciones(){return instrucciones;}
 public void setInstrucciones(String v){instrucciones=v;}
 @Column(name="imagen_url",length=500) private String imagenUrl;
 public String getImagenUrl(){return imagenUrl;}
 public void setImagenUrl(String v){imagenUrl=v;}
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="creado_por") private Usuario creadoPor;
 public Usuario getCreadoPor(){return creadoPor;}
 public void setCreadoPor(Usuario v){creadoPor=v;}
 @Column(name="fecha_creacion",nullable=false) private LocalDateTime fechaCreacion;
 public LocalDateTime getFechaCreacion(){return fechaCreacion;}
 public void setFechaCreacion(LocalDateTime v){fechaCreacion=v;}
}
