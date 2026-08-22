package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.Usuario;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DevolucionController {
    private final DevolucionService devolucionService;
    private final AutoPartesService service;
    private final NotificacionService notificacionService;
    private final MensajeService mensajeService;

    public DevolucionController(DevolucionService devolucionService, AutoPartesService service,
                                NotificacionService notificacionService, MensajeService mensajeService) {
        this.devolucionService = devolucionService;
        this.service = service;
        this.notificacionService = notificacionService;
        this.mensajeService = mensajeService;
    }

    @GetMapping("/vendedor/devoluciones")
    public String devolucionesVendedor(Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null || !usuario.esVendedor()) {
            return "redirect:/";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("devoluciones", devolucionService.listarPendientesVendedor(usuario.getId()));
        agregarContadores(model, usuario);
        return "vendedor-devoluciones";
    }

    @PostMapping("/devoluciones/{id}/resolver")
    public String resolver(@PathVariable Long id, @RequestParam String decision, @RequestParam String respuesta,
                           HttpSession session, RedirectAttributes redirect) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null || !(usuario.esVendedor() || usuario.esAdministrador())) {
            return "redirect:/";
        }
        try {
            devolucionService.resolver(id, "ACEPTAR".equals(decision), respuesta);
            redirect.addFlashAttribute("ok", "Solicitud de devolución resuelta");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return usuario.esAdministrador() ? "redirect:/admin/devoluciones" : "redirect:/vendedor/devoluciones";
    }

    private Usuario usuarioActual(HttpSession session) {
        Long usuarioId = (Long) session.getAttribute("usuarioId");
        return usuarioId == null ? null : service.obtenerUsuario(usuarioId);
    }

    private void agregarContadores(Model model, Usuario usuario) {
        Long usuarioId = usuario == null ? null : usuario.getId();
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(usuarioId));
        model.addAttribute("mensajesNoLeidos", mensajeService.contarNoLeidos(usuarioId));
    }
}
