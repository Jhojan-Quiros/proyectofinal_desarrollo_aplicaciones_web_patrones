package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.*;
import com.autorespuestos.demo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AutoPartesService {
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final VehiculoRepository vehiculoRepository;
    private final CategoriaRepository categoriaRepository;
    private final RepuestoRepository repuestoRepository;
    private final PedidoRepository pedidoRepository;
    private final FirebaseStorageService firebaseStorageService;
    private final FavoritoRepository favoritoRepository;
    private final NotificacionService notificacionService;
    private final ReporteRepository reporteRepository;
    private final PedidoItemRepository pedidoItemRepository;

    public AutoPartesService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                             VehiculoRepository vehiculoRepository, CategoriaRepository categoriaRepository,
                             RepuestoRepository repuestoRepository, PedidoRepository pedidoRepository,
                             FirebaseStorageService firebaseStorageService, FavoritoRepository favoritoRepository,
                             NotificacionService notificacionService, ReporteRepository reporteRepository,
                             PedidoItemRepository pedidoItemRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.categoriaRepository = categoriaRepository;
        this.repuestoRepository = repuestoRepository;
        this.pedidoRepository = pedidoRepository;
        this.firebaseStorageService = firebaseStorageService;
        this.favoritoRepository = favoritoRepository;
        this.notificacionService = notificacionService;
        this.reporteRepository = reporteRepository;
        this.pedidoItemRepository = pedidoItemRepository;
    }

    public Usuario registrar(String nombre, String apellido, String correo, String password, boolean vendedor) {
        if (blank(nombre) || blank(correo) || blank(password)) throw new IllegalArgumentException("Nombre, correo y contraseña son obligatorios");
        if (!correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("El correo debe tener formato usuario@dominio.com");
        if (buscarUsuarioPorCorreo(correo).isPresent()) throw new IllegalArgumentException("El correo ya está registrado");
        if (password.length() < 8) throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");

        Usuario usuario = new Usuario(null, nombre, apellido, correo.toLowerCase(), password, "", EnumSet.of(UserRole.COMPRADOR));
        usuario.getRoles().clear();
        usuario.getRoles().add(obtenerOCrearRol(UserRole.COMPRADOR.name()));
        if (vendedor) {
            usuario.getRoles().add(obtenerOCrearRol(UserRole.VENDEDOR.name()));
        }
        return usuarioRepository.save(usuario);
    }

    public Usuario iniciarSesion(String correo, String password) {
        Usuario usuario = buscarUsuarioPorCorreo(correo).orElseThrow(() -> new IllegalArgumentException("Correo o contraseña incorrectos"));
        if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cuenta bloqueada por 15 minutos");
        }
        if (!usuario.getPassword().equals(password)) {
            usuario.setIntentosFallidos(usuario.getIntentosFallidos() + 1);
            if (usuario.getIntentosFallidos() >= 5) usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(15));
            usuarioRepository.save(usuario);
            throw new IllegalArgumentException("Correo o contraseña incorrectos");
        }
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        return usuarioRepository.save(usuario);
    }

    public void actualizarPerfil(Long usuarioId, String nombre, String apellido, String telefono, String fotoUrl) {
        if (blank(nombre) || blank(apellido)) throw new IllegalArgumentException("Los campos obligatorios no pueden quedar vacíos");
        Usuario usuario = obtenerUsuario(usuarioId);
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setTelefono(telefono);
        usuario.setFotoUrl(fotoUrl);
        usuarioRepository.save(usuario);
    }

    public void cambiarPassword(Long usuarioId, String actual, String nueva, String confirmacion) {
        Usuario usuario = obtenerUsuario(usuarioId);
        if (!usuario.getPassword().equals(actual)) throw new IllegalArgumentException("Contraseña actual incorrecta");
        if (!nueva.equals(confirmacion)) throw new IllegalArgumentException("Las contraseñas no coinciden");
        if (nueva.length() < 8) throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
        usuario.setPassword(nueva);
        usuarioRepository.save(usuario);
    }

    public Vehiculo agregarVehiculo(Long usuarioId, String marca, String modelo, int anio, String cilindrada, String combustible, String color, String placa) {
        validarVehiculo(marca, modelo, anio, cilindrada, combustible);
        Vehiculo vehiculo = new Vehiculo(null, marca, modelo, anio, cilindrada, combustible, color, placa);
        vehiculo.setUsuario(obtenerUsuario(usuarioId));
        return vehiculoRepository.save(vehiculo);
    }

    public void editarVehiculo(Long usuarioId, Long vehiculoId, String marca, String modelo, int anio, String cilindrada, String combustible, String color, String placa) {
        validarVehiculo(marca, modelo, anio, cilindrada, combustible);
        Vehiculo vehiculo = obtenerVehiculo(usuarioId, vehiculoId);
        if (vehiculo.mismosDatos(marca, modelo, anio, cilindrada, combustible, color, placa)) throw new IllegalArgumentException("No hay cambios para guardar");
        vehiculo.setMarca(marca);
        vehiculo.setModelo(modelo);
        vehiculo.setAnio(anio);
        vehiculo.setCilindrada(cilindrada);
        vehiculo.setCombustible(combustible);
        vehiculo.setColor(color);
        vehiculo.setPlaca(placa);
        vehiculoRepository.save(vehiculo);
    }

    public void eliminarVehiculo(Long usuarioId, Long vehiculoId) {
        vehiculoRepository.delete(obtenerVehiculo(usuarioId, vehiculoId));
    }

    public Repuesto crearPublicacion(Long vendedorId, String nombre, String descripcion, BigDecimal precio, Long categoriaId, String condicion, int stock,
                                     String marca, String modelo, int anioDesde, int anioHasta, MultipartFile[] imagenes) {
        Usuario vendedor = obtenerUsuario(vendedorId);
        if (!vendedor.esVendedor()) throw new IllegalArgumentException("Solo un usuario vendedor puede publicar repuestos");
        validarPublicacion(nombre, descripcion, precio, stock);
        List<MultipartFile> archivos = imagenes == null ? List.of() :
                java.util.Arrays.stream(imagenes).filter(f -> f != null && !f.isEmpty()).toList();
        if (archivos.isEmpty()) throw new IllegalArgumentException("Debes agregar al menos una imagen del repuesto");
        if (archivos.size() > 10) throw new IllegalArgumentException("Puedes agregar un máximo de 10 imágenes");
        Repuesto repuesto = new Repuesto(null, nombre, descripcion, precio, obtenerCategoria(categoriaId), condicion, stock, vendedor);
        agregarCompatibilidad(repuesto, marca, modelo, anioDesde, anioHasta);
        int orden = 1;
        for (MultipartFile archivo : archivos) {
            String imagenUrl = firebaseStorageService.subirImagen(archivo);
            if (!imagenUrl.isBlank()) {
                repuesto.getImagenes().add(new RepuestoImagen(repuesto, imagenUrl, orden++));
            }
        }
        return repuestoRepository.save(repuesto);
    }

    public void editarPublicacion(Long id, String nombre, String descripcion, BigDecimal precio, Long categoriaId, String condicion, int stock) {
        validarPublicacion(nombre, descripcion, precio, stock);
        Repuesto repuesto = obtenerRepuesto(id);
        BigDecimal precioAnterior = repuesto.getPrecio();
        repuesto.setNombre(nombre);
        repuesto.setDescripcion(descripcion);
        repuesto.setPrecio(precio);
        repuesto.setCategoria(obtenerCategoria(categoriaId));
        repuesto.setCondicion(condicion);
        repuesto.setStock(stock);
        repuestoRepository.save(repuesto);
        if (precioAnterior != null && precio.compareTo(precioAnterior) < 0) {
            notificarBajaDePrecio(repuesto, precioAnterior, precio);
        }
    }

    public void agregarCompatibilidadAPublicacion(Long vendedorId, Long repuestoId, String marca, String modelo, int anioDesde, int anioHasta) {
        Repuesto repuesto = obtenerRepuesto(repuestoId);
        if (!repuesto.getVendedor().getId().equals(vendedorId)) throw new IllegalArgumentException("Esta publicación no te pertenece");
        if (blank(marca) || blank(modelo)) throw new IllegalArgumentException("Marca y modelo son obligatorios");
        if (anioDesde > anioHasta) throw new IllegalArgumentException("El año desde no puede ser mayor al año hasta");
        agregarCompatibilidad(repuesto, marca, modelo, anioDesde, anioHasta);
        repuestoRepository.save(repuesto);
    }

    private void notificarBajaDePrecio(Repuesto repuesto, BigDecimal precioAnterior, BigDecimal precioNuevo) {
        for (Favorito favorito : favoritoRepository.findByRepuestoId(repuesto.getId())) {
            notificacionService.crear(favorito.getUsuario(), "BAJA_PRECIO",
                    "'" + repuesto.getNombre() + "' bajó de precio: ₡" + precioAnterior + " → ₡" + precioNuevo,
                    "/repuestos/" + repuesto.getId());
        }
    }

    public void pausarPublicacion(Long id) {
        Repuesto repuesto = obtenerRepuesto(id);
        repuesto.setActiva(false);
        repuestoRepository.save(repuesto);
    }

    // Devuelve true si la publicación se eliminó por completo; false si en vez de eso se pausó
    // porque tiene pedidos históricos (entregados o cancelados) que necesitan conservarla.
    @Transactional
    public boolean eliminarPublicacion(Long id) {
        boolean conPedidosActivos = pedidoRepository.findAll().stream()
                .filter(p -> p.getEstado() != EstadoPedido.ENTREGADO && p.getEstado() != EstadoPedido.CANCELADO)
                .flatMap(p -> p.getItems().stream())
                .anyMatch(item -> item.getRepuesto().getId().equals(id));
        if (conPedidosActivos) throw new IllegalArgumentException("No puedes eliminar una publicación con pedidos en curso");

        Repuesto repuesto = obtenerRepuesto(id);
        if (pedidoItemRepository.existsByRepuestoId(id)) {
            // Ya fue parte de algún pedido (entregado o cancelado): no se puede borrar la fila sin
            // romper el historial de esos pedidos, así que se pausa en lugar de eliminarse.
            repuesto.setActiva(false);
            repuestoRepository.save(repuesto);
            return false;
        }
        // Desvincula a nivel SQL cualquier reporte que apunte a este repuesto antes de borrarlo,
        // para evitar que Hibernate confunda una referencia ya cargada con una instancia transitoria.
        reporteRepository.desvincularRepuesto(id);
        repuestoRepository.delete(repuesto);
        return true;
    }

    public List<Repuesto> buscarRepuestos(String texto, Long categoriaId, Long usuarioId, Long vehiculoId) {
        Vehiculo vehiculo = usuarioId == null || vehiculoId == null ? null : obtenerVehiculo(usuarioId, vehiculoId);
        return repuestoRepository.buscar(
                texto == null ? "" : texto,
                categoriaId,
                vehiculo == null ? null : vehiculo.getMarca(),
                vehiculo == null ? null : vehiculo.getModelo(),
                vehiculo == null ? null : vehiculo.getAnio()
        );
    }

    public void agregarAlCarrito(Map<Long, CarritoItem> carrito, Long repuestoId, int cantidad) {
        Repuesto repuesto = obtenerRepuesto(repuestoId);
        int cantidadNueva = carrito.containsKey(repuestoId) ? carrito.get(repuestoId).getCantidad() + Math.max(cantidad, 1) : Math.max(cantidad, 1);
        if (cantidadNueva > repuesto.getStock()) throw new IllegalArgumentException("Solo hay " + repuesto.getStock() + " unidades disponibles");
        carrito.put(repuestoId, new CarritoItem(repuesto, cantidadNueva));
        repuesto.setVecesCarrito(repuesto.getVecesCarrito() + 1);
        repuestoRepository.save(repuesto);
    }

    public void registrarVista(Long repuestoId) {
        Repuesto repuesto = obtenerRepuesto(repuestoId);
        repuesto.setVistas(repuesto.getVistas() + 1);
        repuestoRepository.save(repuesto);
    }

    public void actualizarCarrito(Map<Long, CarritoItem> carrito, Long repuestoId, int cantidad) {
        if (cantidad <= 0) {
            carrito.remove(repuestoId);
            return;
        }
        Repuesto repuesto = obtenerRepuesto(repuestoId);
        if (cantidad > repuesto.getStock()) throw new IllegalArgumentException("Solo hay " + repuesto.getStock() + " unidades disponibles");
        carrito.put(repuestoId, new CarritoItem(repuesto, cantidad));
    }

    public Pedido confirmarPedido(Long compradorId, Map<Long, CarritoItem> carrito, String direccion, String metodoPago) {
        if (carrito.isEmpty()) throw new IllegalArgumentException("El carrito está vacío");
        if (blank(direccion) || blank(metodoPago)) throw new IllegalArgumentException("Dirección de entrega y método de pago son obligatorios");

        Usuario comprador = obtenerUsuario(compradorId);
        Usuario vendedor = carrito.values().iterator().next().getRepuesto().getVendedor();
        long siguiente = pedidoRepository.count() + 1;
        Pedido pedido = new Pedido(null, "AP-" + LocalDate.now().getYear() + "-" + String.format("%04d", siguiente), comprador, vendedor, direccion, metodoPago);

        for (CarritoItem item : carrito.values()) {
            Repuesto repuesto = obtenerRepuesto(item.getRepuesto().getId());
            if (item.getCantidad() > repuesto.getStock()) throw new IllegalArgumentException("Solo hay " + repuesto.getStock() + " unidades disponibles");
            repuesto.setStock(repuesto.getStock() - item.getCantidad());
            repuestoRepository.save(repuesto);
            PedidoItem pedidoItem = new PedidoItem(repuesto, item.getCantidad());
            pedidoItem.setPedido(pedido);
            pedido.getItems().add(pedidoItem);
        }

        pedido.recalcularTotal();
        pedido.agregarHistorial("Correo de confirmación enviado a " + comprador.getCorreo() + ". Tiempo estimado de entrega: 3 a 5 días hábiles");
        Pedido guardado = pedidoRepository.save(pedido);
        carrito.clear();
        notificacionService.crear(vendedor, "PEDIDO",
                "Tienes un nuevo pedido " + guardado.getNumero() + " de " + comprador.getNombreCompleto(),
                "/vendedor/pedidos");
        return guardado;
    }

    public void actualizarEstadoPedido(Long pedidoId, EstadoPedido estado, String numeroGuia, String motivo) {
        Pedido pedido = obtenerPedido(pedidoId);
        if (estado == EstadoPedido.ENVIADO && blank(numeroGuia)) throw new IllegalArgumentException("El número de guía es obligatorio para marcar como Enviado");
        if (estado == EstadoPedido.CANCELADO && blank(motivo)) throw new IllegalArgumentException("El motivo es obligatorio para cancelar");
        pedido.setEstado(estado);
        pedido.setNumeroGuia(numeroGuia);
        pedido.setMotivoCancelacion(motivo);
        pedido.agregarHistorial("Correo de notificación enviado al comprador: " + pedido.getComprador().getCorreo());
        pedidoRepository.save(pedido);
        String mensaje = "Tu pedido " + pedido.getNumero() + " cambió de estado a " + estado;
        if (estado == EstadoPedido.ENVIADO) mensaje += ". Número de guía: " + numeroGuia;
        notificacionService.crear(pedido.getComprador(), "PEDIDO", mensaje, "/pedidos/" + pedido.getId());
    }

    public Usuario obtenerUsuario(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
    }

    public Optional<Usuario> buscarUsuarioPorCorreo(String correo) {
        return usuarioRepository.findByCorreo(correo == null ? "" : correo.toLowerCase());
    }

    public Vehiculo obtenerVehiculo(Long usuarioId, Long vehiculoId) {
        return vehiculoRepository.findByIdAndUsuarioId(vehiculoId, usuarioId).orElseThrow(() -> new IllegalArgumentException("Vehículo no encontrado"));
    }

    public Vehiculo obtenerVehiculoOpcional(Long usuarioId, Long vehiculoId) {
        if (usuarioId == null || vehiculoId == null) return null;
        return vehiculoRepository.findByIdAndUsuarioId(vehiculoId, usuarioId).orElse(null);
    }

    public Repuesto obtenerRepuesto(Long id) {
        return repuestoRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
    }

    public Categoria obtenerCategoria(Long id) {
        return categoriaRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada"));
    }

    public Pedido obtenerPedido(Long id) {
        return pedidoRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
    }

    public List<Categoria> listarCategorias() {
        return categoriaRepository.findByActivaTrueOrderByNombre();
    }

    public List<Repuesto> listarPublicacionesVendedor(Long vendedorId) {
        return repuestoRepository.findByVendedorId(vendedorId);
    }

    public List<Pedido> listarPedidosComprador(Long compradorId) {
        return pedidoRepository.findByCompradorIdOrderByFechaDesc(compradorId);
    }

    public List<Pedido> listarPedidosVendedor(Long vendedorId) {
        return pedidoRepository.findByVendedorIdOrderByFechaDesc(vendedorId);
    }

    public long contarVentasVendedor(Long vendedorId) {
        return pedidoRepository.findByVendedorIdOrderByFechaDesc(vendedorId).stream()
                .filter(p -> p.getEstado() == EstadoPedido.ENTREGADO)
                .count();
    }

    public BigDecimal totalCarrito(Map<Long, CarritoItem> carrito) {
        return carrito.values().stream().map(CarritoItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void validarVehiculo(String marca, String modelo, int anio, String cilindrada, String combustible) {
        int anioActual = LocalDate.now().getYear();
        if (blank(marca) || blank(modelo) || blank(cilindrada) || blank(combustible)) throw new IllegalArgumentException("Marca, modelo, cilindrada y combustible son obligatorios");
        if (anio < 1900 || anio > anioActual) throw new IllegalArgumentException("Año de vehículo no válido");
    }

    private void validarPublicacion(String nombre, String descripcion, BigDecimal precio, int stock) {
        if (blank(nombre) || blank(descripcion)) throw new IllegalArgumentException("Nombre y descripción son obligatorios");
        if (precio == null || precio.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("El precio debe ser mayor a cero");
        if (stock < 1) throw new IllegalArgumentException("El stock debe ser mayor a cero");
    }

    private void agregarCompatibilidad(Repuesto repuesto, String marca, String modelo, int anioDesde, int anioHasta) {
        if (repuesto.getCompatibilidades().stream().anyMatch(c -> c.getMarca().equalsIgnoreCase(marca)
                && c.getModelo().equalsIgnoreCase(modelo) && c.getAnioDesde() == anioDesde && c.getAnioHasta() == anioHasta)) {
            throw new IllegalArgumentException("Esta compatibilidad ya fue agregada");
        }
        Compatibilidad compatibilidad = new Compatibilidad(marca, modelo, anioDesde, anioHasta);
        compatibilidad.setRepuesto(repuesto);
        repuesto.getCompatibilidades().add(compatibilidad);
    }

    private Rol obtenerOCrearRol(String nombre) {
        return rolRepository.findByNombre(nombre).orElseGet(() -> rolRepository.save(new Rol(nombre)));
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
