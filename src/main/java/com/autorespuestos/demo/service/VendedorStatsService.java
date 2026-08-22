package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.EstadoPedido;
import com.autorespuestos.demo.model.Pedido;
import com.autorespuestos.demo.model.PedidoItem;
import com.autorespuestos.demo.model.Repuesto;
import com.autorespuestos.demo.repository.CalificacionRepository;
import com.autorespuestos.demo.repository.PedidoItemRepository;
import com.autorespuestos.demo.repository.PedidoRepository;
import com.autorespuestos.demo.repository.RepuestoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class VendedorStatsService {
    private final PedidoRepository pedidoRepository;
    private final RepuestoRepository repuestoRepository;
    private final PedidoItemRepository pedidoItemRepository;
    private final CalificacionRepository calificacionRepository;

    public VendedorStatsService(PedidoRepository pedidoRepository, RepuestoRepository repuestoRepository,
                                PedidoItemRepository pedidoItemRepository, CalificacionRepository calificacionRepository) {
        this.pedidoRepository = pedidoRepository;
        this.repuestoRepository = repuestoRepository;
        this.pedidoItemRepository = pedidoItemRepository;
        this.calificacionRepository = calificacionRepository;
    }

    public static class MesVentas {
        public String mes;
        public BigDecimal total;
        public int alturaBarra;

        public MesVentas(String mes, BigDecimal total) {
            this.mes = mes;
            this.total = total;
            this.alturaBarra = (int) Math.max(4, Math.min(140, total.doubleValue() / 500));
        }
    }

    public static class ResumenVendedor {
        public BigDecimal ventasDelMes = BigDecimal.ZERO;
        public BigDecimal ingresosDelMes = BigDecimal.ZERO;
        public long publicacionesActivas;
        public double calificacionPromedio;
        public List<MesVentas> ultimosSeisMeses = new ArrayList<>();
    }

    public ResumenVendedor resumen(Long vendedorId) {
        ResumenVendedor resumen = new ResumenVendedor();
        List<Pedido> pedidos = pedidoRepository.findByVendedorIdOrderByFechaDesc(vendedorId).stream()
                .filter(p -> p.getEstado() != EstadoPedido.CANCELADO)
                .toList();

        YearMonth mesActual = YearMonth.now();
        resumen.ventasDelMes = pedidos.stream()
                .filter(p -> YearMonth.from(p.getFecha()).equals(mesActual))
                .map(Pedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        resumen.ingresosDelMes = resumen.ventasDelMes;

        resumen.publicacionesActivas = repuestoRepository.findByVendedorId(vendedorId).stream()
                .filter(Repuesto::isActiva)
                .count();

        Double promedio = calificacionRepository.promedioPorVendedor(vendedorId);
        resumen.calificacionPromedio = promedio == null ? 0 : promedio;

        for (int i = 5; i >= 0; i--) {
            YearMonth mes = mesActual.minusMonths(i);
            BigDecimal total = pedidos.stream()
                    .filter(p -> YearMonth.from(p.getFecha()).equals(mes))
                    .map(Pedido::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            String nombreMes = mes.getMonth().getDisplayName(TextStyle.SHORT, new Locale("es", "ES"));
            resumen.ultimosSeisMeses.add(new MesVentas(nombreMes + " " + mes.getYear(), total));
        }
        return resumen;
    }

    public static class EstadisticaPublicacion {
        public int vistas;
        public int vecesCarrito;
        public int vecesVendido;
        public BigDecimal ingresosGenerados = BigDecimal.ZERO;
    }

    public EstadisticaPublicacion estadisticasPublicacion(Long repuestoId) {
        Repuesto repuesto = repuestoRepository.findById(repuestoId).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
        EstadisticaPublicacion stats = new EstadisticaPublicacion();
        stats.vistas = repuesto.getVistas();
        stats.vecesCarrito = repuesto.getVecesCarrito();
        List<PedidoItem> vendidos = pedidoItemRepository.buscarVendidosPorRepuesto(repuestoId, EstadoPedido.CANCELADO);
        stats.vecesVendido = vendidos.stream().mapToInt(PedidoItem::getCantidad).sum();
        stats.ingresosGenerados = vendidos.stream().map(PedidoItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return stats;
    }
}
