package com.ironhousegym.entity;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="gym_sesiones")
public class SesionEntrenamiento {
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="sesion_plan_id") private SesionPlanificada sesionPlan;
    @Column(length=36) private String tokenRegistro;
    @Column(length=64) private String huella;
    @Column(nullable=false) private int revision;
    public SesionPlanificada getSesionPlan(){return sesionPlan;} public void setSesionPlan(SesionPlanificada v){sesionPlan=v;}
    public String getTokenRegistro(){return tokenRegistro;} public void setTokenRegistro(String v){tokenRegistro=v;}
    public String getHuella(){return huella;} public void setHuella(String v){huella=v;}
    public int getRevision(){return revision;} public void setRevision(int v){revision=v;}
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rutina_id")
    private Rutina rutina;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id")
    private Usuario cliente;
    @Column(nullable=false)
    private LocalDate fecha;
    @Column(length=2000)
    private String observaciones;
    @Column(length=4000)
    private String resultados;
    @Column(nullable=false,length=20)
    private String estado;
    @Column(length=2000)
    private String comentarioEntrenador;
    public Long getId(){return id;}
    public void setId(Long value){this.id=value;}
    public Rutina getRutina(){return rutina;}
    public void setRutina(Rutina value){this.rutina=value;}
    public Usuario getCliente(){return cliente;}
    public void setCliente(Usuario value){this.cliente=value;}
    public LocalDate getFecha(){return fecha;}
    public void setFecha(LocalDate value){this.fecha=value;}
    public String getObservaciones(){return observaciones;}
    public void setObservaciones(String value){this.observaciones=value;}
    public String getResultados(){return resultados;}
    public void setResultados(String value){this.resultados=value;}
    public String getEstado(){return estado;}
    public void setEstado(String value){this.estado=value;}
    public String getComentarioEntrenador(){return comentarioEntrenador;}
    public void setComentarioEntrenador(String value){this.comentarioEntrenador=value;}
}
