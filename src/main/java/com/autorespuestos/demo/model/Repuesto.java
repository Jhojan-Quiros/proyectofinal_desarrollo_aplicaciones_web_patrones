package com.autorespuestos.demo.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "repuestos")
public class Repuesto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_repuesto")
    private Long id;
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;
    private BigDecimal precio;

    @ManyToOne
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    private String condicion;
    private int stock;

    @ManyToOne
    @JoinColumn(name = "id_vendedor", nullable = false)
    private Usuario vendedor;
    private boolean activa = true;

    @OneToMany(mappedBy = "repuesto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<RepuestoImagen> imagenes = new ArrayList<>();

    @OneToMany(mappedBy = "repuesto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Compatibilidad> compatibilidades = new ArrayList<>();

    @OneToMany(mappedBy = "repuesto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Calificacion> calificaciones = new ArrayList<>();

    private int vistas = 0;

    @Column(name = "veces_carrito")
    private int vecesCarrito = 0;

    public Repuesto() {
    }

    public Repuesto(Long id, String nombre, String descripcion, BigDecimal precio, Categoria categoria, String condicion, int stock, Usuario vendedor) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.categoria = categoria;
        this.condicion = condicion;
        this.stock = stock;
        this.vendedor = vendedor;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public String getCondicion() {
        return condicion;
    }

    public void setCondicion(String condicion) {
        this.condicion = condicion;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public Usuario getVendedor() {
        return vendedor;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }

    public List<RepuestoImagen> getImagenes() {
        return imagenes;
    }

    public String getImagenPrincipalUrl() {
        return imagenes.stream()
                .sorted((a, b) -> Integer.compare(a.getOrden(), b.getOrden()))
                .map(RepuestoImagen::getUrlImagen)
                .findFirst()
                .orElse("");
    }

    public List<Compatibilidad> getCompatibilidades() {
        return compatibilidades;
    }

    public boolean esCompatible(Vehiculo vehiculo) {
        return vehiculo != null && compatibilidades.stream().anyMatch(c -> c.aplica(vehiculo));
    }

    public List<Calificacion> getCalificaciones() {
        return calificaciones;
    }

    public double getPromedioCalificacion() {
        return calificaciones.stream().mapToInt(Calificacion::getEstrellas).average().orElse(0);
    }

    public int getEstrellasRedondeadas() {
        return Math.round((float) getPromedioCalificacion());
    }

    public int getCantidadResenas() {
        return calificaciones.size();
    }

    public int getVistas() {
        return vistas;
    }

    public void setVistas(int vistas) {
        this.vistas = vistas;
    }

    public int getVecesCarrito() {
        return vecesCarrito;
    }

    public void setVecesCarrito(int vecesCarrito) {
        this.vecesCarrito = vecesCarrito;
    }
}
