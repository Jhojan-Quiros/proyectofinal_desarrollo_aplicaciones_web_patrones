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
@Table(name = "pedido_historial")
public class PedidoHistorial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historial")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_pedido", nullable = false)
    private Pedido pedido;

    private String estado;
    private String descripcion;

    @Column(name = "fecha_cambio")
    private LocalDateTime fechaCambio = LocalDateTime.now();

    public PedidoHistorial() {
    }

    public PedidoHistorial(Pedido pedido, String estado, String descripcion) {
        this.pedido = pedido;
        this.estado = estado;
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return fechaCambio + " - " + descripcion;
    }
}
