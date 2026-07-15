package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByCompradorIdOrderByFechaDesc(Long compradorId);
    List<Pedido> findByVendedorIdOrderByFechaDesc(Long vendedorId);
}
