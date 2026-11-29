package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="gym_sesiones_planificadas")
public class SesionPlanificada {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rutina_id") private Rutina rutina;
 public Rutina getRutina(){return rutina;}
 public void setRutina(Rutina v){rutina=v;}
 @Column(nullable=false) private int version;
 public int getVersion(){return version;}
 public void setVersion(int v){version=v;}
 @Column(nullable=false) private int orden;
 public int getOrden(){return orden;}
 public void setOrden(int v){orden=v;}
 @Column(nullable=false,length=100) private String nombre;
 public String getNombre(){return nombre;}
 public void setNombre(String v){nombre=v;}
}
