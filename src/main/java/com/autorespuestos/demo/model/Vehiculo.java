package com.autorespuestos.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "vehiculos")
public class Vehiculo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vehiculo")
    private Long id;
    private String marca;
    private String modelo;
    private int anio;
    private String cilindrada;
    private String combustible;
    private String color;
    private String placa;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    public Vehiculo() {
    }

    public Vehiculo(Long id, String marca, String modelo, int anio, String cilindrada, String combustible, String color, String placa) {
        this.id = id;
        this.marca = marca;
        this.modelo = modelo;
        this.anio = anio;
        this.cilindrada = cilindrada;
        this.combustible = combustible;
        this.color = color;
        this.placa = placa;
    }

    public Long getId() {
        return id;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        this.anio = anio;
    }

    public String getCilindrada() {
        return cilindrada;
    }

    public void setCilindrada(String cilindrada) {
        this.cilindrada = cilindrada;
    }

    public String getCombustible() {
        return combustible;
    }

    public void setCombustible(String combustible) {
        this.combustible = combustible;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getPlaca() {
        return placa;
    }

    public void setPlaca(String placa) {
        this.placa = placa;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public boolean mismosDatos(String marca, String modelo, int anio, String cilindrada, String combustible, String color, String placa) {
        return this.marca.equalsIgnoreCase(marca)
                && this.modelo.equalsIgnoreCase(modelo)
                && this.anio == anio
                && this.cilindrada.equalsIgnoreCase(cilindrada)
                && this.combustible.equalsIgnoreCase(combustible)
                && normal(this.color).equalsIgnoreCase(normal(color))
                && normal(this.placa).equalsIgnoreCase(normal(placa));
    }

    private String normal(String value) {
        return value == null ? "" : value.trim();
    }
}
