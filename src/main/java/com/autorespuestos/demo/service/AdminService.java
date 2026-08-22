package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.Categoria;
import com.autorespuestos.demo.model.EstadoReporte;
import com.autorespuestos.demo.model.Repuesto;
import com.autorespuestos.demo.model.Reporte;
import com.autorespuestos.demo.model.UserRole;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.repository.CategoriaRepository;
import com.autorespuestos.demo.repository.PedidoItemRepository;
import com.autorespuestos.demo.repository.RepuestoRepository;
import com.autorespuestos.demo.repository.ReporteRepository;
import com.autorespuestos.demo.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {
    private static final String CATEGORIA_GENERAL = "General";

    private final CategoriaRepository categoriaRepository;
    private final RepuestoRepository repuestoRepository;
    private final ReporteRepository reporteRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;
    private final PedidoItemRepository pedidoItemRepository;

    public AdminService(CategoriaRepository categoriaRepository, RepuestoRepository repuestoRepository,
                        ReporteRepository reporteRepository, UsuarioRepository usuarioRepository,
                        NotificacionService notificacionService, PedidoItemRepository pedidoItemRepository) {
        this.categoriaRepository = categoriaRepository;
        this.repuestoRepository = repuestoRepository;
        this.reporteRepository = reporteRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionService = notificacionService;
        this.pedidoItemRepository = pedidoItemRepository;
    }

    public List<Categoria> listarCategorias() {
        return categoriaRepository.findAll();
    }

    public Categoria crearCategoria(String nombre, String descripcion) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio");
        }
        if (categoriaRepository.findByNombre(nombre.trim()).isPresent()) {
            throw new IllegalArgumentException("Ya existe una categoría con ese nombre");
        }
        return categoriaRepository.save(new Categoria(null, nombre.trim(), descripcion));
    }

    public void desactivarCategoria(Long id) {
        Categoria categoria = categoriaRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));
        if (categoria.getNombre().equalsIgnoreCase(CATEGORIA_GENERAL)) {
            throw new IllegalArgumentException("La categoría General no puede desactivarse");
        }
        Categoria general = obtenerOCrearCategoriaGeneral();
        for (Repuesto repuesto : repuestoRepository.findAll()) {
            if (repuesto.getCategoria().getId().equals(id)) {
                repuesto.setCategoria(general);
                repuestoRepository.save(repuesto);
            }
        }
        categoria.setActiva(false);
        categoriaRepository.save(categoria);
    }

    public void activarCategoria(Long id) {
        Categoria categoria = categoriaRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));
        if (categoria.isActiva()) {
            throw new IllegalArgumentException("La categoría ya está activa");
        }
        categoria.setActiva(true);
        categoriaRepository.save(categoria);
    }

    private Categoria obtenerOCrearCategoriaGeneral() {
        return categoriaRepository.findByNombre(CATEGORIA_GENERAL)
                .orElseGet(() -> categoriaRepository.save(new Categoria(null, CATEGORIA_GENERAL, "Categoría general para repuestos reclasificados")));
    }

    public Reporte reportarPublicacion(Long repuestoId, Long usuarioId, String motivo, String descripcion) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debes indicar el motivo del reporte");
        }
        Repuesto repuesto = repuestoRepository.findById(repuestoId).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
        Usuario reportante = usuarioRepository.findById(usuarioId).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Reporte reporte = reporteRepository.save(new Reporte(repuesto, reportante, motivo, descripcion));
        for (Usuario admin : usuarioRepository.buscarPorRol(UserRole.ADMINISTRADOR.name())) {
            notificacionService.crear(admin, "REPORTE",
                    "Nuevo reporte sobre '" + repuesto.getNombre() + "': " + motivo,
                    "/admin/reportes/" + reporte.getId());
        }
        return reporte;
    }

    public List<Reporte> listarTodosLosReportes() {
        return reporteRepository.findAllByOrderByFechaDesc();
    }

    public Reporte obtenerReporte(Long id) {
        return reporteRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Reporte no encontrado"));
    }

    @Transactional
    public void resolverReporte(Long id, String accion, String resolucion) {
        Reporte reporte = obtenerReporte(id);
        if (reporte.getEstado() != EstadoReporte.PENDIENTE) {
            throw new IllegalArgumentException("Este reporte ya fue resuelto");
        }
        Repuesto repuesto = reporte.getRepuesto();
        Usuario vendedor = repuesto.getVendedor();
        Usuario reportante = reporte.getReportante();
        Long repuestoId = repuesto.getId();
        String repuestoNombre = repuesto.getNombre();
        boolean eliminar = false;
        switch (accion) {
            case "DESESTIMAR" -> reporte.setEstado(EstadoReporte.DESESTIMADO);
            case "ADVERTIR" -> reporte.setEstado(EstadoReporte.VENDEDOR_ADVERTIDO);
            case "ELIMINAR" -> {
                reporte.setEstado(EstadoReporte.PUBLICACION_ELIMINADA);
                eliminar = true;
            }
            default -> throw new IllegalArgumentException("Acción de resolución no válida");
        }
        reporte.setResolucion(resolucion);
        reporteRepository.save(reporte);

        if (accion.equals("ADVERTIR")) {
            notificacionService.crear(vendedor, "ADVERTENCIA",
                    "Recibiste una advertencia sobre tu publicación '" + repuestoNombre + "': " + resolucion,
                    "/repuestos/" + repuestoId);
        }
        notificacionService.crear(reportante, "REPORTE_RESUELTO",
                "Tu reporte sobre '" + repuestoNombre + "' fue revisado: " + reporte.getEstado(), null);

        if (eliminar) {
            if (pedidoItemRepository.existsByRepuestoId(repuestoId)) {
                // Ya fue parte de algún pedido: no se puede borrar la fila sin romper el
                // historial de esos pedidos, así que se pausa en lugar de eliminarse.
                repuesto.setActiva(false);
                repuestoRepository.save(repuesto);
                notificacionService.crear(vendedor, "ELIMINACION",
                        "Tu publicación '" + repuestoNombre + "' fue pausada por incumplir las normas: " + resolucion,
                        "/publicaciones");
            } else {
                notificacionService.crear(vendedor, "ELIMINACION",
                        "Tu publicación '" + repuestoNombre + "' fue eliminada por incumplir las normas: " + resolucion,
                        "/publicaciones");
                // Rompe primero, a nivel SQL, cualquier referencia de reportes hacia este repuesto
                // (incluyendo la de este mismo reporte, ya modificado en memoria) y limpia el
                // contexto de persistencia, para que Hibernate no confunda esa referencia con una
                // instancia "transitoria" al hacer el flush previo al DELETE de repuestos.
                reporteRepository.desvincularRepuesto(repuestoId);
                repuestoRepository.delete(repuesto);
            }
        }
    }
}
