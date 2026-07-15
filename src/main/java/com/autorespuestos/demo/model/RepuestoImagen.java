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
@Table(name = "repuesto_imagenes")
public class RepuestoImagen {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_imagen")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_repuesto", nullable = false)
    private Repuesto repuesto;

    @Column(name = "url_imagen", nullable = false)
    private String urlImagen;

    private int orden = 1;

    public RepuestoImagen() {
    }

    public RepuestoImagen(Repuesto repuesto, String urlImagen, int orden) {
        this.repuesto = repuesto;
        this.urlImagen = urlImagen;
        this.orden = orden;
    }

    public String getUrlImagen() {
        return urlImagen;
    }

    public int getOrden() {
        return orden;
    }
}
