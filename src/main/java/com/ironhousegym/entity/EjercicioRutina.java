package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="gym_ejercicios_rutina")
public class EjercicioRutina {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rutina_id")
    private Rutina rutina;
    @Column(nullable=false,length=100)
    private String nombre;
    @Column(nullable=false)
    private Integer series;
    @Column(nullable=false,length=50)
    private String repeticiones;
    @Column(nullable=false)
    private Integer descansoSegundos;
    public Long getId(){return id;}
    public void setId(Long value){this.id=value;}
    public Rutina getRutina(){return rutina;}
    public void setRutina(Rutina value){this.rutina=value;}
    public String getNombre(){return nombre;}
    public void setNombre(String value){this.nombre=value;}
    public Integer getSeries(){return series;}
    public void setSeries(Integer value){this.series=value;}
    public String getRepeticiones(){return repeticiones;}
    public void setRepeticiones(String value){this.repeticiones=value;}
    public Integer getDescansoSegundos(){return descansoSegundos;}
    public void setDescansoSegundos(Integer value){this.descansoSegundos=value;}
}
