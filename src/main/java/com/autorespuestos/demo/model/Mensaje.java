package com.autorespuestos.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "mensajes")
public class Mensaje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mensaje")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_repuesto", nullable = false)
    private Repuesto repuesto;

    @ManyToOne
    @JoinColumn(name = "id_remitente", nullable = false)
    private Usuario remitente;

    @ManyToOne
    @JoinColumn(name = "id_destinatario", nullable = false)
    private Usuario destinatario;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String contenido;

    private boolean leido = false;

    @Column(name = "fecha_creacion")
    private LocalDateTime fecha = LocalDateTime.now();

    public Mensaje() {
    }

    public Mensaje(Repuesto repuesto, Usuario remitente, Usuario destinatario, String contenido) {
        this.repuesto = repuesto;
        this.remitente = remitente;
        this.destinatario = destinatario;
        this.contenido = contenido;
    }

    public Long getId() {
        return id;
    }

    public Repuesto getRepuesto() {
        return repuesto;
    }

    public Usuario getRemitente() {
        return remitente;
    }

    public Usuario getDestinatario() {
        return destinatario;
    }

    public String getContenido() {
        return contenido;
    }

    public boolean isLeido() {
        return leido;
    }

    public void setLeido(boolean leido) {
        this.leido = leido;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
