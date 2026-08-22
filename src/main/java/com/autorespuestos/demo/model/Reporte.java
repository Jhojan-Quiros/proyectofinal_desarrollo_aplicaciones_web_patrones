package com.autorespuestos.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reportes")
public class Reporte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_repuesto")
    private Repuesto repuesto;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario reportante;

    private String motivo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    private EstadoReporte estado = EstadoReporte.PENDIENTE;

    @Column(name = "resolucion", columnDefinition = "TEXT")
    private String resolucion;

    @Column(name = "fecha_creacion")
    private LocalDateTime fecha = LocalDateTime.now();

    public Reporte() {
    }

    public Reporte(Repuesto repuesto, Usuario reportante, String motivo, String descripcion) {
        this.repuesto = repuesto;
        this.reportante = reportante;
        this.motivo = motivo;
        this.descripcion = descripcion;
    }

    public Long getId() {
        return id;
    }

    public Repuesto getRepuesto() {
        return repuesto;
    }

    public Usuario getReportante() {
        return reportante;
    }

    public String getMotivo() {
        return motivo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public EstadoReporte getEstado() {
        return estado;
    }

    public void setEstado(EstadoReporte estado) {
        this.estado = estado;
    }

    public String getResolucion() {
        return resolucion;
    }

    public void setResolucion(String resolucion) {
        this.resolucion = resolucion;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
