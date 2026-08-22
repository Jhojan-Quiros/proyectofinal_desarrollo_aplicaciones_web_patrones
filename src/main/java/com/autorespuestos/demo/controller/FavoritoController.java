package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.service.AutoPartesService;
import com.autorespuestos.demo.service.FavoritoService;
import com.autorespuestos.demo.service.MensajeService;
import com.autorespuestos.demo.service.NotificacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/favoritos")
public class FavoritoController {
    private final FavoritoService favoritoService;
    private final AutoPartesService service;
    private final NotificacionService notificacionService;
    private final MensajeService mensajeService;

    public FavoritoController(FavoritoService favoritoService, AutoPartesService service,
                              NotificacionService notificacionService, MensajeService mensajeService) {
        this.favoritoService = favoritoService;
        this.service = service;
        this.notificacionService = notificacionService;
        this.mensajeService = mensajeService;
    }

    @GetMapping
    public String listar(Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        model.addAttribute("usuario", usuario);
        model.addAttribute("favoritos", favoritoService.listar(usuario.getId()));
        model.addAttribute("notificacionesNoLeidas", notificacionService.contarNoLeidas(usuario.getId()));
        model.addAttribute("mensajesNoLeidos", mensajeService.contarNoLeidos(usuario.getId()));
        return "favoritos";
    }

    @PostMapping("/{id}/quitar")
    public String quitar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            favoritoService.quitarPorId(usuarioActual(session).getId(), id);
            redirect.addFlashAttribute("ok", "Repuesto eliminado de favoritos");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/favoritos";
    }

    private Usuario usuarioActual(HttpSession session) {
        Long usuarioId = (Long) session.getAttribute("usuarioId");
        return usuarioId == null ? null : service.obtenerUsuario(usuarioId);
    }
}
