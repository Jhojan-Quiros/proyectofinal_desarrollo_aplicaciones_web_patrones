package com.autorespuestos.demo.controller;

import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.service.AutoPartesService;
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
@RequestMapping("/mensajes")
public class MensajeController {
    private final MensajeService mensajeService;
    private final AutoPartesService service;
    private final NotificacionService notificacionService;

    public MensajeController(MensajeService mensajeService, AutoPartesService service,
                             NotificacionService notificacionService) {
        this.mensajeService = mensajeService;
        this.service = service;
        this.notificacionService = notificacionService;
    }

    @GetMapping
    public String bandeja(Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        model.addAttribute("usuario", usuario);
        model.addAttribute("hilos", mensajeService.listarBandeja(usuario.getId()));
        agregarContadores(model, usuario);
        return "mensajes";
    }

    @GetMapping("/{repuestoId}/{contraparteId}")
    public String hilo(@PathVariable Long repuestoId, @PathVariable Long contraparteId, Model model, HttpSession session) {
        Usuario usuario = usuarioActual(session);
        model.addAttribute("usuario", usuario);
        model.addAttribute("repuesto", service.obtenerRepuesto(repuestoId));
        model.addAttribute("contraparte", service.obtenerUsuario(contraparteId));
        model.addAttribute("mensajes", mensajeService.listarHilo(repuestoId, usuario.getId(), contraparteId));
        agregarContadores(model, usuario);
        return "mensaje-hilo";
    }

    @PostMapping("/{repuestoId}/{contraparteId}/enviar")
    public String enviar(@PathVariable Long repuestoId, @PathVariable Long contraparteId, @RequestParam String contenido,
                         HttpSession session, RedirectAttributes redirect) {
        try {
            mensajeService.enviar(repuestoId, usuarioActual(session).getId(), contraparteId, contenido);
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/mensajes/" + repuestoId + "/" + contraparteId;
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
