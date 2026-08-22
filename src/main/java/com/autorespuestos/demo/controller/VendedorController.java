package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.service.AutoPartesService;
import com.autorespuestos.demo.service.MensajeService;
import com.autorespuestos.demo.service.NotificacionService;
import com.autorespuestos.demo.service.VendedorStatsService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class VendedorController {
    private final VendedorStatsService statsService;
    private final AutoPartesService service;
    private final NotificacionService notificacionService;
    private final MensajeService mensajeService;

    public VendedorController(VendedorStatsService statsService, AutoPartesService service,
                              NotificacionService notificacionService, MensajeService mensajeService) {
        this.statsService = statsService;
        this.service = service;
        this.notificacionService = notificacionService;
        this.mensajeService = mensajeService;
    }

    @GetMapping("/vendedor/dashboard")
    public String dashboard(Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        if (usuario == null || !usuario.esVendedor()) {
            return "redirect:/";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("resumen", statsService.resumen(usuario.getId()));
        agregarContadores(model, usuario);
        return "vendedor-dashboard";
    }

    @GetMapping("/publicaciones/{id}/estadisticas")
    public String estadisticasPublicacion(@PathVariable Long id, Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        var repuesto = service.obtenerRepuesto(id);
        if (usuario == null || !repuesto.getVendedor().getId().equals(usuario.getId())) {
            return "redirect:/";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("repuesto", repuesto);
        model.addAttribute("stats", statsService.estadisticasPublicacion(id));
        agregarContadores(model, usuario);
        return "publicacion-estadisticas";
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
