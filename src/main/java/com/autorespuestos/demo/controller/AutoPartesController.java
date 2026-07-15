package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.CarritoItem;
import com.autorespuestos.demo.model.EstadoPedido;
import com.autorespuestos.demo.model.Pedido;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.model.Vehiculo;
import com.autorespuestos.demo.service.AutoPartesService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class AutoPartesController {
    private final AutoPartesService service;

    public AutoPartesController(AutoPartesService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String inicio(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long categoria,
                         @RequestParam(required = false) Long vehiculo,
                         Model model,
                         HttpSession session) {
        Usuario usuario = usuarioActual(session);
        Long usuarioId = usuario == null ? null : usuario.getId();
        model.addAttribute("repuestos", service.buscarRepuestos(q, categoria, usuarioId, vehiculo));
        model.addAttribute("categorias", service.listarCategorias());
        model.addAttribute("usuario", usuario);
        model.addAttribute("vehiculos", usuario == null ? java.util.List.of() : usuario.getVehiculos());
        model.addAttribute("vehiculoSeleccionado", vehiculo);
        model.addAttribute("q", q);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("carritoCantidad", carrito(session).values().stream().mapToInt(CarritoItem::getCantidad).sum());
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @PostMapping("/login")
    public String loginPost(@RequestParam String correo, @RequestParam String password, HttpSession session, RedirectAttributes redirect) {
        try {
            session.setAttribute("usuarioId", service.iniciarSesion(correo, password).getId());
            redirect.addFlashAttribute("ok", "Sesion iniciada correctamente");
            return "redirect:/";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/registro")
    public String registro(@RequestParam String nombre, @RequestParam(defaultValue = "") String apellido,
                           @RequestParam String correo, @RequestParam String password,
                           @RequestParam(defaultValue = "false") boolean vendedor,
                           HttpSession session, RedirectAttributes redirect) {
        try {
            session.setAttribute("usuarioId", service.registrar(nombre, apellido, correo, password, vendedor).getId());
            redirect.addFlashAttribute("ok", "Usuario registrado correctamente");
            return "redirect:/";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/login";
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
        model.addAttribute("usuario", requireUsuario(session));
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
        Vehiculo vehiculo = usuario == null || usuario.getVehiculos().isEmpty() ? null : usuario.getVehiculos().get(0);
        model.addAttribute("repuesto", service.obtenerRepuesto(id));
        model.addAttribute("usuario", usuario);
        model.addAttribute("vehiculoActivo", vehiculo);
        return "detalle";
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
        return "publicaciones";
    }

    @PostMapping("/publicaciones")
    public String crearPublicacion(@RequestParam String nombre, @RequestParam String descripcion, @RequestParam BigDecimal precio,
                                   @RequestParam Long categoriaId, @RequestParam String condicion, @RequestParam int stock,
                                   @RequestParam String marca, @RequestParam String modelo, @RequestParam int anioDesde,
                                   @RequestParam int anioHasta,
                                   @RequestParam(required = false) MultipartFile imagen,
                                   HttpSession session, RedirectAttributes redirect) {
        try {
            service.crearPublicacion(requireUsuario(session).getId(), nombre, descripcion, precio, categoriaId, condicion, stock, marca, modelo, anioDesde, anioHasta, imagen);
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

    @PostMapping("/publicaciones/{id}/pausar")
    public String pausarPublicacion(@PathVariable Long id, RedirectAttributes redirect) {
        service.pausarPublicacion(id);
        redirect.addFlashAttribute("ok", "Publicacion pausada correctamente");
        return "redirect:/publicaciones";
    }

    @PostMapping("/publicaciones/{id}/eliminar")
    public String eliminarPublicacion(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            service.eliminarPublicacion(id);
            redirect.addFlashAttribute("ok", "Publicacion eliminada correctamente");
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
        model.addAttribute("items", carrito.values());
        model.addAttribute("total", service.totalCarrito(carrito));
        model.addAttribute("usuario", usuarioActual(session));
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
        return "pedidos";
    }

    @GetMapping("/pedidos/{id}")
    public String pedidoDetalle(@PathVariable Long id, Model model, HttpSession session) {
        model.addAttribute("usuario", requireUsuario(session));
        model.addAttribute("pedido", service.obtenerPedido(id));
        return "pedido-detalle";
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
}
