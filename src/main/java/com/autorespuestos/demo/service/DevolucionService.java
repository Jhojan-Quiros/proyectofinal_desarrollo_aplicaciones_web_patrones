package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.Devolucion;
import com.autorespuestos.demo.model.EstadoDevolucion;
import com.autorespuestos.demo.model.EstadoPedido;
import com.autorespuestos.demo.model.Pedido;
import com.autorespuestos.demo.model.UserRole;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.repository.DevolucionRepository;
import com.autorespuestos.demo.repository.PedidoRepository;
import com.autorespuestos.demo.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DevolucionService {
    private final DevolucionRepository devolucionRepository;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;

    public DevolucionService(DevolucionRepository devolucionRepository, PedidoRepository pedidoRepository,
                             UsuarioRepository usuarioRepository, NotificacionService notificacionService) {
        this.devolucionRepository = devolucionRepository;
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionService = notificacionService;
    }

    public Devolucion solicitar(Long pedidoId, Long compradorId, String motivo, String descripcion, String fotoUrl) {
        Pedido pedido = pedidoRepository.findById(pedidoId).orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        if (!pedido.getComprador().getId().equals(compradorId)) {
            throw new IllegalArgumentException("Este pedido no te pertenece");
        }
        if (!pedido.puedeSolicitarDevolucion()) {
            throw new IllegalArgumentException("Solo puedes solicitar devolución dentro de los 7 días posteriores a la entrega");
        }
        if (devolucionRepository.existsByPedidoId(pedidoId)) {
            throw new IllegalArgumentException("Ya existe una solicitud de devolución para este pedido");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debes indicar el motivo de la devolución");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción es obligatoria");
        }
        Devolucion devolucion = devolucionRepository.save(new Devolucion(pedido, motivo, descripcion, fotoUrl));
        notificacionService.crear(pedido.getVendedor(), "DEVOLUCION",
                "El comprador solicitó una devolución del pedido " + pedido.getNumero(), "/vendedor/devoluciones");
        for (Usuario admin : usuarioRepository.buscarPorRol(UserRole.ADMINISTRADOR.name())) {
            notificacionService.crear(admin, "DEVOLUCION",
                    "Nueva solicitud de devolución para el pedido " + pedido.getNumero(), "/admin/devoluciones");
        }
        return devolucion;
    }

    public List<Devolucion> listarPendientesVendedor(Long vendedorId) {
        return devolucionRepository.findByPedidoVendedorIdOrderByFechaDesc(vendedorId);
    }

    public List<Devolucion> listarPendientesAdmin() {
        return devolucionRepository.findByEstadoOrderByFechaDesc(EstadoDevolucion.PENDIENTE);
    }

    public Devolucion obtener(Long id) {
        return devolucionRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Solicitud de devolución no encontrada"));
    }

    public void resolver(Long id, boolean aceptar, String respuesta) {
        Devolucion devolucion = obtener(id);
        if (devolucion.getEstado() != EstadoDevolucion.PENDIENTE) {
            throw new IllegalArgumentException("Esta solicitud ya fue resuelta");
        }
        if (respuesta == null || respuesta.isBlank()) {
            throw new IllegalArgumentException("Debes justificar la decisión");
        }
        devolucion.setEstado(aceptar ? EstadoDevolucion.ACEPTADA : EstadoDevolucion.RECHAZADA);
        devolucion.setRespuesta(respuesta);
        devolucionRepository.save(devolucion);
        Pedido pedido = devolucion.getPedido();
        if (aceptar) {
            pedido.setEstado(EstadoPedido.EN_DEVOLUCION);
            pedidoRepository.save(pedido);
        }
        notificacionService.crear(pedido.getComprador(), "DEVOLUCION_RESUELTA",
                "Tu solicitud de devolución del pedido " + pedido.getNumero() + " fue " + (aceptar ? "aceptada" : "rechazada") + ": " + respuesta,
                "/pedidos/" + pedido.getId());
    }
}
