package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="movimientos")
public class Movimiento {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private LocalDateTime fecha;
 @Column(nullable=false,length=150) private String actor;
 @Column(nullable=false,length=100) private String accion;
 @Column(nullable=false,length=500) private String detalle;
 protected Movimiento(){}
 public Movimiento(String actor,String accion,String detalle){
 this.fecha=LocalDateTime.now();this.actor=actor;this.accion=accion;this.detalle=detalle;
 }
 public Long getId(){return id;}
 public LocalDateTime getFecha(){return fecha;}
 public String getActor(){return actor;}
 public String getAccion(){return accion;}
 public String getDetalle(){return detalle;}
}
