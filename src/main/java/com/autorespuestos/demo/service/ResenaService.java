package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.Calificacion;
import com.autorespuestos.demo.model.EstadoPedido;
import com.autorespuestos.demo.model.Pedido;
import com.autorespuestos.demo.model.PedidoItem;
import com.autorespuestos.demo.repository.CalificacionRepository;
import com.autorespuestos.demo.repository.PedidoRepository;
import com.autorespuestos.demo.repository.RepuestoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ResenaService {
    private final CalificacionRepository calificacionRepository;
    private final PedidoRepository pedidoRepository;
    private final RepuestoRepository repuestoRepository;

    public ResenaService(CalificacionRepository calificacionRepository, PedidoRepository pedidoRepository, RepuestoRepository repuestoRepository) {
        this.calificacionRepository = calificacionRepository;
        this.pedidoRepository = pedidoRepository;
        this.repuestoRepository = repuestoRepository;
    }

    public void calificar(Long pedidoId, Long repuestoId, Long compradorId, int estrellas, String comentario) {
        Pedido pedido = pedidoRepository.findById(pedidoId).orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        if (!pedido.getComprador().getId().equals(compradorId)) {
            throw new IllegalArgumentException("Este pedido no te pertenece");
        }
        if (pedido.getEstado() != EstadoPedido.ENTREGADO) {
            throw new IllegalArgumentException("Solo puedes calificar pedidos entregados");
        }
        boolean incluyeRepuesto = pedido.getItems().stream().map(PedidoItem::getRepuesto).anyMatch(r -> r.getId().equals(repuestoId));
        if (!incluyeRepuesto) {
            throw new IllegalArgumentException("El repuesto no pertenece a este pedido");
        }
        if (estrellas < 1 || estrellas > 5) {
            throw new IllegalArgumentException("La calificación debe estar entre 1 y 5 estrellas");
        }
        if (comentario != null && comentario.length() > 500) {
            throw new IllegalArgumentException("El comentario no puede superar 500 caracteres");
        }
        if (calificacionRepository.existsByPedidoIdAndRepuestoIdAndCompradorId(pedidoId, repuestoId, compradorId)) {
            throw new IllegalArgumentException("Ya calificaste este repuesto para este pedido");
        }
        var repuesto = repuestoRepository.findById(repuestoId).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
        calificacionRepository.save(new Calificacion(pedido, repuesto, pedido.getComprador(), estrellas, comentario));
    }

    public List<Calificacion> listarPorRepuesto(Long repuestoId) {
        return calificacionRepository.findByRepuestoIdOrderByFechaDesc(repuestoId);
    }

    public boolean yaCalifico(Long pedidoId, Long repuestoId, Long compradorId) {
        return calificacionRepository.existsByPedidoIdAndRepuestoIdAndCompradorId(pedidoId, repuestoId, compradorId);
    }

    public double promedioVendedor(Long vendedorId) {
        Double promedio = calificacionRepository.promedioPorVendedor(vendedorId);
        return promedio == null ? 0 : promedio;
    }
}
