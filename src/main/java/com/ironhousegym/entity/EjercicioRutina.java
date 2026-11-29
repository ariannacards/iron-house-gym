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
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="catalogo_id") private EjercicioCatalogo catalogo;
 public EjercicioCatalogo getCatalogo(){return catalogo;}
 public void setCatalogo(EjercicioCatalogo v){catalogo=v;}
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="sesion_plan_id") private SesionPlanificada sesionPlan;
 public SesionPlanificada getSesionPlan(){return sesionPlan;}
 public void setSesionPlan(SesionPlanificada v){sesionPlan=v;}
 @Column(name="instrucciones_especificas",nullable=false,length=2000) private String instruccionesEspecificas = "";
 public String getInstruccionesEspecificas(){return instruccionesEspecificas;}
 public void setInstruccionesEspecificas(String v){instruccionesEspecificas=v;}
 @Column(nullable=false) private int orden;
 public int getOrden(){return orden;}
 public void setOrden(int v){orden=v;}
 @Column(name="descripcion_catalogo",length=2000) private String descripcionCatalogo = "";
 public String getDescripcionCatalogo(){return descripcionCatalogo;}
 public void setDescripcionCatalogo(String v){descripcionCatalogo=v;}
 @Column(name="instrucciones_catalogo",length=2000) private String instruccionesCatalogo = "";
 public String getInstruccionesCatalogo(){return instruccionesCatalogo;}
 public void setInstruccionesCatalogo(String v){instruccionesCatalogo=v;}
 @Column(name="imagen_catalogo",length=500) private String imagenCatalogo;
 public String getImagenCatalogo(){return imagenCatalogo;}
 public void setImagenCatalogo(String v){imagenCatalogo=v;}
}
