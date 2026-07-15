package com.autorespuestos.demo.model;

import java.math.BigDecimal;

public class CarritoItem {
    private Repuesto repuesto;
    private int cantidad;

    public CarritoItem(Repuesto repuesto, int cantidad) {
        this.repuesto = repuesto;
        this.cantidad = cantidad;
    }

    public Repuesto getRepuesto() {
        return repuesto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getSubtotal() {
        return repuesto.getPrecio().multiply(BigDecimal.valueOf(cantidad));
    }
}
