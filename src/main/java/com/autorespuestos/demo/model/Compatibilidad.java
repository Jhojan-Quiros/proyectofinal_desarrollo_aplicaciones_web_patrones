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
@Table(name = "repuesto_compatibilidades")
public class Compatibilidad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_compatibilidad")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_repuesto", nullable = false)
    private Repuesto repuesto;

    private String marca;
    private String modelo;

    @Column(name = "anio_desde")
    private int anioDesde;

    @Column(name = "anio_hasta")
    private int anioHasta;

    public Compatibilidad() {
    }

    public Compatibilidad(String marca, String modelo, int anioDesde, int anioHasta) {
        this.marca = marca;
        this.modelo = modelo;
        this.anioDesde = anioDesde;
        this.anioHasta = anioHasta;
    }

    public String getMarca() {
        return marca;
    }

    public Repuesto getRepuesto() {
        return repuesto;
    }

    public void setRepuesto(Repuesto repuesto) {
        this.repuesto = repuesto;
    }

    public String getModelo() {
        return modelo;
    }

    public int getAnioDesde() {
        return anioDesde;
    }

    public int getAnioHasta() {
        return anioHasta;
    }

    public boolean aplica(Vehiculo vehiculo) {
        return marca.equalsIgnoreCase(vehiculo.getMarca())
                && modelo.equalsIgnoreCase(vehiculo.getModelo())
                && vehiculo.getAnio() >= anioDesde
                && vehiculo.getAnio() <= anioHasta;
    }
}
