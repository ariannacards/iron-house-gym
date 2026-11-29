
package com.ironhousegym.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "membresias")
public class Membresia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entrenador_id", nullable = false)
    private Usuario entrenador;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_membresia", nullable = true, length = 20)
    private TipoMembresia tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_membresia_id", nullable = false)
    private TipoMembresiaCatalogo tipoCatalogo;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDate fechaRegistro;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoMembresia estado = EstadoMembresia.VIGENTE;

    public Membresia() {
    }

    @Column(name = "plan_nombre_contratado", length = 80)
    private String planNombreContratado;
    @Column(name = "precio_contratado", precision = 10, scale = 2)
    private java.math.BigDecimal precioContratado;
    @Column(name = "duracion_contratada")
    private Integer duracionContratada;
    @Column(name = "datos_plan_origen", length = 50)
    private String datosPlanOrigen;

    public String getNombrePlan() {
        return planNombreContratado != null ? planNombreContratado
                : tipoCatalogo != null ? tipoCatalogo.getNombre()
                : tipo != null ? tipo.getEtiqueta() : "Plan no disponible";
    }
    public java.math.BigDecimal getPrecioPlan() {
        return precioContratado != null ? precioContratado : tipoCatalogo == null ? null : tipoCatalogo.getPrecio();
    }
    public Integer getDuracionPlan() {
        return duracionContratada != null ? duracionContratada : tipoCatalogo == null ? null : tipoCatalogo.getDuracionDias();
    }
    public String getDatosPlanOrigen() { return datosPlanOrigen; }
    public EstadoMembresia getEstadoActual() {
        return com.ironhousegym.domain.VigenciaMembresia.estado(estado,fechaVencimiento,
                com.ironhousegym.domain.FechaInicioMembresia.hoy());
    }
    public boolean tieneCondicionesConservadas() { return planNombreContratado != null; }

    /** Conserva valores conocidos sin reconstruir ni sobrescribir historia anterior. */
    public void conservarCondiciones(String origen) {
        if (planNombreContratado == null && tipoCatalogo != null) {
            planNombreContratado = tipoCatalogo.getNombre();
            precioContratado = tipoCatalogo.getPrecio();
            duracionContratada = tipoCatalogo.getDuracionDias();
            datosPlanOrigen = origen;
        }
    }

    @PrePersist
    public void inicializarFechaRegistro() {
        if (fechaRegistro == null) {
            fechaRegistro = LocalDate.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario cliente) {
        this.cliente = cliente;
    }

    public Usuario getEntrenador() {
        return entrenador;
    }

    public void setEntrenador(Usuario entrenador) {
        this.entrenador = entrenador;
    }

    public TipoMembresia getTipo() {
        return tipo;
    }

    public void setTipo(TipoMembresia tipo) {
        this.tipo = tipo;
    }

    public TipoMembresiaCatalogo getTipoCatalogo() {
        return tipoCatalogo;
    }

    public void setTipoCatalogo(TipoMembresiaCatalogo tipoCatalogo) {
        this.tipoCatalogo = tipoCatalogo;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDate fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public EstadoMembresia getEstado() {
        return com.ironhousegym.domain.VigenciaMembresia.estado(estado, fechaVencimiento, LocalDate.now());
    }

    public void setEstado(EstadoMembresia estado) {
        this.estado = estado;
    }
}
