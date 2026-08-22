package com.autorespuestos.demo.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Long id;

    @Column(name = "numero_pedido", nullable = false, unique = true)
    private String numero;

    @ManyToOne
    @JoinColumn(name = "id_comprador", nullable = false)
    private Usuario comprador;

    @ManyToOne
    @JoinColumn(name = "id_vendedor", nullable = false)
    private Usuario vendedor;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PedidoItem> items = new ArrayList<>();

    @Column(name = "direccion_entrega", columnDefinition = "TEXT")
    private String direccionEntrega;

    @Column(name = "metodo_pago")
    private String metodoPago;

    @Enumerated(EnumType.STRING)
    private EstadoPedido estado = EstadoPedido.PENDIENTE;

    @Column(name = "fecha_pedido")
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "numero_guia")
    private String numeroGuia;

    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;

    @Column(name = "fecha_entrega")
    private LocalDateTime fechaEntrega;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PedidoHistorial> historial = new ArrayList<>();

    private BigDecimal total = BigDecimal.ZERO;

    public Pedido() {
    }

    public Pedido(Long id, String numero, Usuario comprador, Usuario vendedor, String direccionEntrega, String metodoPago) {
        this.id = id;
        this.numero = numero;
        this.comprador = comprador;
        this.vendedor = vendedor;
        this.direccionEntrega = direccionEntrega;
        this.metodoPago = metodoPago;
        agregarHistorial("Pedido creado: PENDIENTE");
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public Usuario getComprador() {
        return comprador;
    }

    public Usuario getVendedor() {
        return vendedor;
    }

    public List<PedidoItem> getItems() {
        return items;
    }

    public String getDireccionEntrega() {
        return direccionEntrega;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedido estado) {
        this.estado = estado;
        if (estado == EstadoPedido.ENTREGADO && fechaEntrega == null) {
            fechaEntrega = LocalDateTime.now();
        }
        agregarHistorial("Estado actualizado a " + estado);
    }

    public LocalDateTime getFechaEntrega() {
        return fechaEntrega;
    }

    public boolean puedeSolicitarDevolucion() {
        return estado == EstadoPedido.ENTREGADO && fechaEntrega != null
                && fechaEntrega.isAfter(LocalDateTime.now().minusDays(7));
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getNumeroGuia() {
        return numeroGuia;
    }

    public void setNumeroGuia(String numeroGuia) {
        this.numeroGuia = numeroGuia;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }

    public List<PedidoHistorial> getHistorial() {
        return historial;
    }

    public BigDecimal getTotal() {
        return total == null ? BigDecimal.ZERO : total;
    }

    public void recalcularTotal() {
        this.total = items.stream().map(PedidoItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void agregarHistorial(String descripcion) {
        this.historial.add(new PedidoHistorial(this, estado.name(), descripcion));
    }
}
