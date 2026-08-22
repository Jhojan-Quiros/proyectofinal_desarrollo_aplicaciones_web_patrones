package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.EstadoPedido;
import com.autorespuestos.demo.model.PedidoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PedidoItemRepository extends JpaRepository<PedidoItem, Long> {
    @Query("select pi from PedidoItem pi where pi.repuesto.id = :repuestoId and pi.pedido.estado <> :estadoExcluido")
    List<PedidoItem> buscarVendidosPorRepuesto(@Param("repuestoId") Long repuestoId, @Param("estadoExcluido") EstadoPedido estadoExcluido);

    boolean existsByRepuestoId(Long repuestoId);
}
