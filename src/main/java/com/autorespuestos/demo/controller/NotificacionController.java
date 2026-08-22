package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.service.AutoPartesService;
import com.autorespuestos.demo.service.MensajeService;
import com.autorespuestos.demo.service.NotificacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionController {
    private final NotificacionService notificacionService;
    private final AutoPartesService service;
    private final MensajeService mensajeService;

    public NotificacionController(NotificacionService notificacionService, AutoPartesService service, MensajeService mensajeService) {
        this.notificacionService = notificacionService;
        this.service = service;
        this.mensajeService = mensajeService;
    }

    @GetMapping
    public String listar(Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        model.addAttribute("usuario", usuario);
        model.addAttribute("notificaciones", notificacionService.listarYMarcarLeidas(usuario.getId()));
        model.addAttribute("notificacionesNoLeidas", 0);
        model.addAttribute("mensajesNoLeidos", mensajeService.contarNoLeidos(usuario.getId()));
        return "notificaciones";
    }

    private Usuario usuarioActual(HttpSession session) {
        Long usuarioId = (Long) session.getAttribute("usuarioId");
        return usuarioId == null ? null : service.obtenerUsuario(usuarioId);
    }
}
