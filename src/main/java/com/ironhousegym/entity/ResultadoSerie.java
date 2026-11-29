package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="gym_resultados_serie")
public class ResultadoSerie {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sesion_id") private SesionEntrenamiento sesion;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="ejercicio_id") private EjercicioRutina ejercicio;
 @Column(nullable=false) private int revision;
 @Column(nullable=false) private int numero;
 // NULL conserva un resultado pendiente en borrador; confirmar exige un valor.
 @Column private Integer repeticiones;
 @Column(precision=19,scale=3) private BigDecimal peso;
 @Column(nullable=false,length=2000) private String observaciones;
 public Long getId(){return id;}
 public SesionEntrenamiento getSesion(){return sesion;} public void setSesion(SesionEntrenamiento v){sesion=v;}
 public EjercicioRutina getEjercicio(){return ejercicio;} public void setEjercicio(EjercicioRutina v){ejercicio=v;}
 public int getRevision(){return revision;} public void setRevision(int v){revision=v;}
 public int getNumero(){return numero;} public void setNumero(int v){numero=v;}
 public Integer getRepeticiones(){return repeticiones;} public void setRepeticiones(Integer v){repeticiones=v;}
 public BigDecimal getPeso(){return peso;} public void setPeso(BigDecimal v){peso=v;}
 public String getObservaciones(){return observaciones;} public void setObservaciones(String v){observaciones=v;}
}
