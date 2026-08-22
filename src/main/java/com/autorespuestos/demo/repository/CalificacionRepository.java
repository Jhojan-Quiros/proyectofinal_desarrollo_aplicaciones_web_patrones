package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Calificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {
    List<Calificacion> findByRepuestoIdOrderByFechaDesc(Long repuestoId);

    boolean existsByPedidoIdAndRepuestoIdAndCompradorId(Long pedidoId, Long repuestoId, Long compradorId);

    @Query("select avg(c.estrellas) from Calificacion c where c.repuesto.vendedor.id = :vendedorId")
    Double promedioPorVendedor(@Param("vendedorId") Long vendedorId);
}
