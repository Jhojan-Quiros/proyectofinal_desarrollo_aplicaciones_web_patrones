package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.Categoria;
import com.autorespuestos.demo.model.EstadoReporte;
import com.autorespuestos.demo.model.Reporte;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.service.AdminService;
import com.autorespuestos.demo.service.AutoPartesService;
import com.autorespuestos.demo.service.DevolucionService;
import com.autorespuestos.demo.service.MensajeService;
import com.autorespuestos.demo.service.NotificacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final AdminService adminService;
    private final AutoPartesService service;
    private final NotificacionService notificacionService;
    private final MensajeService mensajeService;
    private final DevolucionService devolucionService;

    public AdminController(AdminService adminService, AutoPartesService service, NotificacionService notificacionService,
                           MensajeService mensajeService, DevolucionService devolucionService) {
        this.adminService = adminService;
        this.service = service;
        this.notificacionService = notificacionService;
        this.mensajeService = mensajeService;
        this.devolucionService = devolucionService;
    }

    @GetMapping
    public String panel(Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireAdmin(session, redirect);
        if (usuario == null) return "redirect:/";
        java.util.List<Categoria> categorias = adminService.listarCategorias();
        java.util.List<Reporte> reportes = adminService.listarTodosLosReportes();
        model.addAttribute("usuario", usuario);
        model.addAttribute("categoriasActivas", categorias.stream().filter(Categoria::isActiva).count());
        model.addAttribute("categoriasTotal", categorias.size());
        model.addAttribute("reportesPendientes", reportes.stream().filter(r -> r.getEstado() == EstadoReporte.PENDIENTE).count());
        model.addAttribute("reportesTotal", reportes.size());
        model.addAttribute("devolucionesPendientes", devolucionService.listarPendientesAdmin().size());
        agregarContadores(model, usuario);
        return "admin-dashboard";
    }

    @GetMapping("/categorias")
    public String categorias(Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireAdmin(session, redirect);
        if (usuario == null) return "redirect:/";
        model.addAttribute("usuario", usuario);
        model.addAttribute("categorias", adminService.listarCategorias());
        agregarContadores(model, usuario);
        return "admin-categorias";
    }

    @PostMapping("/categorias")
    public String crearCategoria(@RequestParam String nombre, @RequestParam(required = false, defaultValue = "") String descripcion,
                                 HttpSession session, RedirectAttributes redirect) {
        if (requireAdmin(session, redirect) == null) return "redirect:/";
        try {
            adminService.crearCategoria(nombre, descripcion);
            redirect.addFlashAttribute("ok", "Categoría creada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/desactivar")
    public String desactivarCategoria(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        if (requireAdmin(session, redirect) == null) return "redirect:/";
        try {
            adminService.desactivarCategoria(id);
            redirect.addFlashAttribute("ok", "Categoría desactivada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/activar")
    public String activarCategoria(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        if (requireAdmin(session, redirect) == null) return "redirect:/";
        try {
            adminService.activarCategoria(id);
            redirect.addFlashAttribute("ok", "Categoría activada correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    @GetMapping("/reportes")
    public String reportes(Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireAdmin(session, redirect);
        if (usuario == null) return "redirect:/";
        model.addAttribute("usuario", usuario);
        model.addAttribute("reportes", adminService.listarTodosLosReportes());
        agregarContadores(model, usuario);
        return "admin-reportes";
    }

    @GetMapping("/reportes/{id}")
    public String reporteDetalle(@PathVariable Long id, Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireAdmin(session, redirect);
        if (usuario == null) return "redirect:/";
        model.addAttribute("usuario", usuario);
        model.addAttribute("reporte", adminService.obtenerReporte(id));
        agregarContadores(model, usuario);
        return "admin-reporte-detalle";
    }

    @PostMapping("/reportes/{id}/resolver")
    public String resolverReporte(@PathVariable Long id, @RequestParam String accion, @RequestParam String resolucion,
                                  HttpSession session, RedirectAttributes redirect) {
        if (requireAdmin(session, redirect) == null) return "redirect:/";
        try {
            adminService.resolverReporte(id, accion, resolucion);
            redirect.addFlashAttribute("ok", "Reporte resuelto correctamente");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/reportes";
    }

    @GetMapping("/devoluciones")
    public String devoluciones(Model model, HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = requireAdmin(session, redirect);
        if (usuario == null) return "redirect:/";
        model.addAttribute("usuario", usuario);
        model.addAttribute("devoluciones", devolucionService.listarPendientesAdmin());
        agregarContadores(model, usuario);
        return "admin-devoluciones";
    }

    private Usuario requireAdmin(HttpSession session, RedirectAttributes redirect) {
        Long usuarioId = (Long) session.getAttribute("usuarioId");
        Usuario usuario = usuarioId == null ? null : service.obtenerUsuario(usuarioId);
        if (usuario == null || !usuario.esAdministrador()) {
            redirect.addFlashAttribute("error", "No tienes permisos de administrador");
            return null;
        }
        return usuario;
    }

    private void agregarContadores(Model model, Usuario usuario) {
        Long usuarioId = usuario == null ? null : usuario.getId();
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(usuarioId));
        model.addAttribute("mensajesNoLeidos", mensajeService.contarNoLeidos(usuarioId));
    }
}
