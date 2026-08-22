package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Devolucion;
import com.autorespuestos.demo.model.EstadoDevolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {
    List<Devolucion> findByEstadoOrderByFechaDesc(EstadoDevolucion estado);

    List<Devolucion> findByPedidoVendedorIdOrderByFechaDesc(Long vendedorId);

    Optional<Devolucion> findByPedidoId(Long pedidoId);

    boolean existsByPedidoId(Long pedidoId);
}
