package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.Notificacion;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.repository.NotificacionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificacionService {
    private final NotificacionRepository notificacionRepository;

    public NotificacionService(NotificacionRepository notificacionRepository) {
        this.notificacionRepository = notificacionRepository;
    }

    public void crear(Usuario usuario, String tipo, String mensaje, String enlace) {
        notificacionRepository.save(new Notificacion(usuario, tipo, mensaje, enlace));
    }

    public List<Notificacion> listarYMarcarLeidas(Long usuarioId) {
        List<Notificacion> notificaciones = notificacionRepository.findByUsuarioIdOrderByFechaDesc(usuarioId);
        notificaciones.stream().filter(n -> !n.isLeida()).forEach(n -> {
            n.setLeida(true);
            notificacionRepository.save(n);
        });
        return notificaciones;
    }

    public long contarNoLeidas(Long usuarioId) {
        if (usuarioId == null) return 0;
        return notificacionRepository.countByUsuarioIdAndLeidaFalse(usuarioId);
    }
}
