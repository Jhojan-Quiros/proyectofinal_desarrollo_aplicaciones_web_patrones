package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.CarritoItem;
import com.autorespuestos.demo.model.EstadoPedido;
import com.autorespuestos.demo.model.Pedido;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.model.Vehiculo;
import com.autorespuestos.demo.service.AdminService;
import com.autorespuestos.demo.service.AutoPartesService;
import com.autorespuestos.demo.service.DevolucionService;
import com.autorespuestos.demo.service.FavoritoService;
import com.autorespuestos.demo.service.MensajeService;
import com.autorespuestos.demo.service.NotificacionService;
import com.autorespuestos.demo.service.ResenaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class AutoPartesController {
    private final AutoPartesService service;
    private final FavoritoService favoritoService;
    private final MensajeService mensajeService;
    private final NotificacionService notificacionService;
    private final ResenaService resenaService;
    private final AdminService adminService;
    private final DevolucionService devolucionService;

    public AutoPartesController(AutoPartesService service, FavoritoService favoritoService, MensajeService mensajeService,
                                NotificacionService notificacionService, ResenaService resenaService,
                                AdminService adminService, DevolucionService devolucionService) {
        this.service = service;
        this.favoritoService = favoritoService;
        this.mensajeService = mensajeService;
        this.notificacionService = notificacionService;
        this.resenaService = resenaService;
        this.adminService = adminService;
        this.devolucionService = devolucionService;
    }

    @GetMapping("/")
    public String inicio(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long categoria,
                         @RequestParam(required = false) Long vehiculo,
                         Model model,
                         HttpSession session) {
        Usuario usuario = usuarioActual(session);
        Long usuarioId = usuario == null ? null : usuario.getId();
        if (usuario != null && vehiculo != null) {
            session.setAttribute("vehiculoActivoId", vehiculo);
        }
        Long vehiculoIndicadorId = vehiculo != null ? vehiculo : (usuario == null ? null : (Long) session.getAttribute("vehiculoActivoId"));
        Vehiculo vehiculoActivo = service.obtenerVehiculoOpcional(usuarioId, vehiculoIndicadorId);

        model.addAttribute("repuestos", service.buscarRepuestos(q, categoria, usuarioId, vehiculo));
        model.addAttribute("categorias", service.listarCategorias());
        model.addAttribute("usuario", usuario);
        model.addAttribute("vehiculos", usuario == null ? java.util.List.of() : usuario.getVehiculos());
        model.addAttribute("vehiculoSeleccionado", vehiculo);
        model.addAttribute("vehiculoActivo", vehiculoActivo);
        model.addAttribute("q", q);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("carritoCantidad", carrito(session).values().stream().mapToInt(CarritoItem::getCantidad).sum());
        model.addAttribute("favoritosIds", favoritoService.idsFavoritos(usuarioId));
        agregarContadores(model, usuario);
        return "index";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String redirect, Model model) {
        model.addAttribute("redirect", redirect);
        return "login";
    }

    @PostMapping("/login")
    public String loginPost(@RequestParam String correo, @RequestParam String password,
                            @RequestParam(required = false) String redirect,
                            HttpSession session, RedirectAttributes redirectAttrs) {
        try {
            session.setAttribute("usuarioId", service.iniciarSesion(correo, password).getId());
            redirectAttrs.addFlashAttribute("ok", "Sesion iniciada correctamente");
            return "redirect:" + destinoSeguro(redirect);
        } catch (IllegalArgumentException ex) {
            redirectAttrs.addFlashAttribute("error", ex.getMessage());
            return "redirect:/login" + parametroRedirect(redirect);
        }
    }

    @PostMapping("/registro")
    public String registro(@RequestParam String nombre, @RequestParam(defaultValue = "") String apellido,
                           @RequestParam String correo, @RequestParam String password,
                           @RequestParam(defaultValue = "false") boolean vendedor,
                           @RequestParam(required = false) String redirect,
                           HttpSession session, RedirectAttributes redirectAttrs) {
        try {
            session.setAttribute("usuarioId", service.registrar(nombre, apellido, correo, password, vendedor).getId());
            redirectAttrs.addFlashAttribute("ok", "Usuario registrado correctamente");
            return "redirect:" + destinoSeguro(redirect);
        } catch (IllegalArgumentException ex) {
            redirectAttrs.addFlashAttribute("error", ex.getMessage());
            return "redirect:/login" + parametroRedirect(redirect);
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/perfil")
    public String perfil(Model model, HttpSession session) {
        Usuario usuario = requireUsuario(session);
        model.addAttribute("usuario", usuario);
        agregarContadores(model, usuario);
        return "perfil";
    }

    @PostMapping("/perfil")
    public String actualizarPerfil(@RequestParam String nombre, @RequestParam String apellido,
                                   @RequestParam String telefono, @RequestParam String fotoUrl,
                                   HttpSession session, RedirectAttributes redirect) {
        try {
            service.actualizarPerfil(requireUsuario(session).getId(), nombre, apellido, telefono, fotoUrl);
            redirect.addFlashAttribute("ok", "Perfil actualizado correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/password")
    public String cambiarPassword(@RequestParam String actual, @RequestParam String nueva,
                                  @RequestParam String confirmacion, HttpSession session, RedirectAttributes redirect) {
        try {
            service.cambiarPassword(requireUsuario(session).getId(), actual, nueva, confirmacion);
            redirect.addFlashAttribute("ok", "Contrasena actualizada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/perfil";
    }

    @GetMapping("/vehiculos")
    public String vehiculos(Model model, HttpSession session) {
        Usuario usuario = requireUsuario(session);
        model.addAttribute("usuario", usuario);
        agregarContadores(model, usuario);
        return "vehiculos";
    }

    @PostMapping("/vehiculos")
    public String agregarVehiculo(@RequestParam String marca, @RequestParam String modelo, @RequestParam int anio,
                                  @RequestParam String cilindrada, @RequestParam String combustible,
                                  @RequestParam(defaultValue = "") String color, @RequestParam(defaultValue = "") String placa,
                                  HttpSession session, RedirectAttributes redirect) {
        try {
            service.agregarVehiculo(requireUsuario(session).getId(), marca, modelo, anio, cilindrada, combustible, color, placa);
            redirect.addFlashAttribute("ok", "Vehiculo agregado correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/vehiculos";
    }

    @PostMapping("/vehiculos/{id}/editar")
    public String editarVehiculo(@PathVariable Long id, @RequestParam String marca, @RequestParam String modelo, @RequestParam int anio,
                                 @RequestParam String cilindrada, @RequestParam String combustible,
                                 @RequestParam(defaultValue = "") String color, @RequestParam(defaultValue = "") String placa,
                                 HttpSession session, RedirectAttributes redirect) {
        try {
            service.editarVehiculo(requireUsuario(session).getId(), id, marca, modelo, anio, cilindrada, combustible, color, placa);
            redirect.addFlashAttribute("ok", "Vehiculo actualizado correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/vehiculos";
    }

    @PostMapping("/vehiculos/{id}/eliminar")
    public String eliminarVehiculo(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        service.eliminarVehiculo(requireUsuario(session).getId(), id);
        redirect.addFlashAttribute("ok", "Vehiculo eliminado");
        return "redirect:/vehiculos";
    }

    @GetMapping("/repuestos/{id}")
    public String detalle(@PathVariable Long id, Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        Long usuarioId = usuario == null ? null : usuario.getId();
        Long vehiculoActivoId = usuario == null ? null : (Long) session.getAttribute("vehiculoActivoId");
        Vehiculo vehiculoActivo = vehiculoActivoId != null ? service.obtenerVehiculoOpcional(usuarioId, vehiculoActivoId)
                : (usuario == null || usuario.getVehiculos().isEmpty() ? null : usuario.getVehiculos().get(0));

        service.registrarVista(id);
        var repuesto = service.obtenerRepuesto(id);

        model.addAttribute("repuesto", repuesto);
        model.addAttribute("usuario", usuario);
        model.addAttribute("vehiculoActivo", vehiculoActivo);
        model.addAttribute("esFavorito", favoritoService.estaEnFavoritos(usuarioId, id));
        model.addAttribute("resenas", resenaService.listarPorRepuesto(id));
        model.addAttribute("otrasPublicaciones", service.listarPublicacionesVendedor(repuesto.getVendedor().getId()).stream()
                .filter(r -> r.isActiva() && !r.getId().equals(id)).limit(6).toList());
        double vendedorPromedio = resenaService.promedioVendedor(repuesto.getVendedor().getId());
        model.addAttribute("vendedorPromedio", vendedorPromedio);
        model.addAttribute("vendedorEstrellas", Math.round((float) vendedorPromedio));
        model.addAttribute("vendedorVentas", service.contarVentasVendedor(repuesto.getVendedor().getId()));
        agregarContadores(model, usuario);
        return "detalle";
    }

    @GetMapping("/vendedores/{id}")
    public String perfilVendedor(@PathVariable Long id, Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        Usuario vendedor = service.obtenerUsuario(id);
        model.addAttribute("usuario", usuario);
        model.addAttribute("vendedor", vendedor);
        double vendedorPromedio = resenaService.promedioVendedor(id);
        model.addAttribute("vendedorPromedio", vendedorPromedio);
        model.addAttribute("vendedorEstrellas", Math.round((float) vendedorPromedio));
        model.addAttribute("vendedorVentas", service.contarVentasVendedor(id));
        model.addAttribute("publicacionesActivas", service.listarPublicacionesVendedor(id).stream().filter(r -> r.isActiva()).toList());
        agregarContadores(model, usuario);
        return "vendedor-publico";
    }

    @PostMapping("/repuestos/{id}/favorito")
    public String alternarFavorito(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null) {
            return "redirect:/login";
        }
        boolean agregado = favoritoService.alternar(usuario.getId(), id);
        redirect.addFlashAttribute("ok", agregado ? "Repuesto agregado a favoritos" : "Repuesto eliminado de favoritos");
        return "redirect:/repuestos/" + id;
    }

    @PostMapping("/repuestos/{id}/contactar")
    public String contactarVendedor(@PathVariable Long id, @RequestParam String mensaje, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null) {
            return "redirect:/login";
        }
        try {
            mensajeService.contactarVendedor(id, usuario.getId(), mensaje);
            var repuesto = service.obtenerRepuesto(id);
            redirect.addFlashAttribute("ok", "Mensaje enviado al vendedor");
            return "redirect:/mensajes/" + id + "/" + repuesto.getVendedor().getId();
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/repuestos/" + id;
        }
    }

    @PostMapping("/repuestos/{id}/reportar")
    public String reportarPublicacion(@PathVariable Long id, @RequestParam String motivo,
                                      @RequestParam(defaultValue = "") String descripcion,
                                      HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null) {
            return "redirect:/login";
        }
        try {
            adminService.reportarPublicacion(id, usuario.getId(), motivo, descripcion);
            redirect.addFlashAttribute("ok", "Tu reporte fue enviado y será revisado");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/repuestos/" + id;
    }

    @GetMapping("/publicaciones")
    public String publicaciones(Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireUsuario(session);
        if (!usuario.esVendedor()) {
            redirect.addFlashAttribute("error", "No tienes permisos para publicar repuestos");
            return "redirect:/";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("categorias", service.listarCategorias());
        model.addAttribute("publicaciones", service.listarPublicacionesVendedor(usuario.getId()));
        agregarContadores(model, usuario);
        return "publicaciones";
    }

    @PostMapping("/publicaciones")
    public String crearPublicacion(@RequestParam String nombre, @RequestParam String descripcion, @RequestParam BigDecimal precio,
                                   @RequestParam Long categoriaId, @RequestParam String condicion, @RequestParam int stock,
                                   @RequestParam String marca, @RequestParam String modelo, @RequestParam int anioDesde,
                                   @RequestParam int anioHasta,
                                   @RequestParam(required = false) MultipartFile[] imagenes,
                                   HttpSession session, RedirectAttributes redirect) {
        try {
            service.crearPublicacion(requireUsuario(session).getId(), nombre, descripcion, precio, categoriaId, condicion, stock, marca, modelo, anioDesde, anioHasta, imagenes);
            redirect.addFlashAttribute("ok", "Publicacion creada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/publicaciones";
    }

    @PostMapping("/publicaciones/{id}/editar")
    public String editarPublicacion(@PathVariable Long id, @RequestParam String nombre, @RequestParam String descripcion,
                                    @RequestParam BigDecimal precio, @RequestParam Long categoriaId,
                                    @RequestParam String condicion, @RequestParam int stock, RedirectAttributes redirect) {
        try {
            service.editarPublicacion(id, nombre, descripcion, precio, categoriaId, condicion, stock);
            redirect.addFlashAttribute("ok", "Publicacion actualizada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/publicaciones";
    }

    @PostMapping("/publicaciones/{id}/compatibilidad")
    public String agregarCompatibilidad(@PathVariable Long id, @RequestParam String marca, @RequestParam String modelo,
                                        @RequestParam int anioDesde, @RequestParam int anioHasta,
                                        HttpSession session, RedirectAttributes redirect) {
        try {
            service.agregarCompatibilidadAPublicacion(requireUsuario(session).getId(), id, marca, modelo, anioDesde, anioHasta);
            redirect.addFlashAttribute("ok", "Compatibilidad agregada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/publicaciones";
    }

    @PostMapping("/publicaciones/{id}/pausar")
    public String pausarPublicacion(@PathVariable Long id, RedirectAttributes redirect) {
        service.pausarPublicacion(id);
        redirect.addFlashAttribute("ok", "Publicacion pausada correctamente");
        return "redirect:/publicaciones";
    }

    @PostMapping("/publicaciones/{id}/eliminar")
    public String eliminarPublicacion(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            boolean eliminada = service.eliminarPublicacion(id);
            redirect.addFlashAttribute("ok", eliminada
                    ? "Publicacion eliminada correctamente"
                    : "Esta publicación ya tiene pedidos asociados, así que se pausó en lugar de eliminarse para conservar el historial de esos pedidos");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/publicaciones";
    }

    @PostMapping("/carrito/agregar")
    public String agregarCarrito(@RequestParam Long repuestoId, @RequestParam(defaultValue = "1") int cantidad,
                                 HttpSession session, RedirectAttributes redirect) {
        try {
            service.agregarAlCarrito(carrito(session), repuestoId, cantidad);
            redirect.addFlashAttribute("ok", "Repuesto agregado al carrito");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/carrito";
    }

    @GetMapping("/carrito")
    public String carritoVista(Model model, HttpSession session) {
        Map<Long, CarritoItem> carrito = carrito(session);
        Usuario usuario = usuarioActual(session);
        model.addAttribute("items", carrito.values());
        model.addAttribute("total", service.totalCarrito(carrito));
        model.addAttribute("usuario", usuario);
        agregarContadores(model, usuario);
        return "carrito";
    }

    @PostMapping("/carrito/actualizar")
    public String actualizarCarrito(@RequestParam Long repuestoId, @RequestParam int cantidad, HttpSession session, RedirectAttributes redirect) {
        try {
            service.actualizarCarrito(carrito(session), repuestoId, cantidad);
            redirect.addFlashAttribute("ok", "Carrito actualizado");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/carrito";
    }

    @PostMapping("/checkout")
    public String checkout(@RequestParam String direccion, @RequestParam String metodoPago,
                           HttpSession session, RedirectAttributes redirect) {
        try {
            Pedido pedido = service.confirmarPedido(requireUsuario(session).getId(), carrito(session), direccion, metodoPago);
            redirect.addFlashAttribute("ok", "Pedido confirmado. Numero de pedido: " + pedido.getNumero());
            return "redirect:/pedidos/" + pedido.getId();
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/carrito";
        }
    }

    @GetMapping("/pedidos")
    public String pedidos(Model model, HttpSession session) {
        Usuario usuario = requireUsuario(session);
        model.addAttribute("usuario", usuario);
        model.addAttribute("pedidos", service.listarPedidosComprador(usuario.getId()));
        agregarContadores(model, usuario);
        return "pedidos";
    }

    @GetMapping("/pedidos/{id}")
    public String pedidoDetalle(@PathVariable Long id, Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireUsuario(session);
        Pedido pedido = service.obtenerPedido(id);
        boolean autorizado = pedido.getComprador().getId().equals(usuario.getId())
                || pedido.getVendedor().getId().equals(usuario.getId())
                || usuario.esAdministrador();
        if (!autorizado) {
            redirect.addFlashAttribute("error", "No tienes acceso a este pedido");
            return "redirect:/pedidos";
        }
        java.util.Set<Long> calificados = pedido.getItems().stream()
                .map(item -> item.getRepuesto().getId())
                .filter(repuestoId -> resenaService.yaCalifico(id, repuestoId, usuario.getId()))
                .collect(java.util.stream.Collectors.toSet());
        model.addAttribute("usuario", usuario);
        model.addAttribute("pedido", pedido);
        model.addAttribute("calificados", calificados);
        agregarContadores(model, usuario);
        return "pedido-detalle";
    }

    @PostMapping("/pedidos/{id}/calificar")
    public String calificarPedido(@PathVariable Long id, @RequestParam Long repuestoId, @RequestParam int estrellas,
                                  @RequestParam(required = false, defaultValue = "") String comentario,
                                  HttpSession session, RedirectAttributes redirect) {
        try {
            resenaService.calificar(id, repuestoId, requireUsuario(session).getId(), estrellas, comentario);
            redirect.addFlashAttribute("ok", "Gracias por tu calificación");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pedidos/" + id;
    }

    @PostMapping("/pedidos/{id}/devolucion")
    public String solicitarDevolucion(@PathVariable Long id, @RequestParam String motivo, @RequestParam String descripcion,
                                      @RequestParam(required = false, defaultValue = "") String fotoUrl,
                                      HttpSession session, RedirectAttributes redirect) {
        try {
            devolucionService.solicitar(id, requireUsuario(session).getId(), motivo, descripcion, fotoUrl);
            redirect.addFlashAttribute("ok", "Tu solicitud de devolución fue enviada");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pedidos/" + id;
    }

    @GetMapping("/vendedor/pedidos")
    public String pedidosVendedor(Model model, HttpSession session) {
        Usuario usuario = requireUsuario(session);
        if (!usuario.esVendedor()) {
            return "redirect:/";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("pedidos", service.listarPedidosVendedor(usuario.getId()));
        model.addAttribute("estados", EstadoPedido.values());
        agregarContadores(model, usuario);
        return "vendedor-pedidos";
    }

    @PostMapping("/vendedor/pedidos/{id}/estado")
    public String actualizarPedido(@PathVariable Long id, @RequestParam EstadoPedido estado,
                                   @RequestParam(defaultValue = "") String numeroGuia,
                                   @RequestParam(defaultValue = "") String motivo,
                                   RedirectAttributes redirect) {
        try {
            service.actualizarEstadoPedido(id, estado, numeroGuia, motivo);
            redirect.addFlashAttribute("ok", "Estado actualizado y comprador notificado");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/vendedor/pedidos";
    }

    @SuppressWarnings("unchecked")
    private Map<Long, CarritoItem> carrito(HttpSession session) {
        Map<Long, CarritoItem> carrito = (Map<Long, CarritoItem>) session.getAttribute("carrito");
        if (carrito == null) {
            carrito = new LinkedHashMap<>();
            session.setAttribute("carrito", carrito);
        }
        return carrito;
    }

    private Usuario usuarioActual(HttpSession session) {
        Long usuarioId = (Long) session.getAttribute("usuarioId");
        return usuarioId == null ? null : service.obtenerUsuario(usuarioId);
    }

    private Usuario requireUsuario(HttpSession session) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null) throw new IllegalArgumentException("Debe iniciar sesion");
        return usuario;
    }

    private String destinoSeguro(String redirect) {
        if (redirect == null || redirect.isBlank() || !redirect.startsWith("/")
                || redirect.startsWith("//") || redirect.contains("://")) {
            return "/";
        }
        return redirect;
    }

    private String parametroRedirect(String redirect) {
        if (redirect == null || redirect.isBlank()) return "";
        return "?redirect=" + UriUtils.encode(redirect, StandardCharsets.UTF_8);
    }

    private void agregarContadores(Model model, Usuario usuario) {
        Long usuarioId = usuario == null ? null : usuario.getId();
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(usuarioId));
        model.addAttribute("mensajesNoLeidos", mensajeService.contarNoLeidos(usuarioId));
    }
}
