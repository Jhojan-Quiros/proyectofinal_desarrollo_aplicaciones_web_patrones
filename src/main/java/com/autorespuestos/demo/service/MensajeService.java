package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.Mensaje;
import com.autorespuestos.demo.model.Repuesto;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.repository.MensajeRepository;
import com.autorespuestos.demo.repository.RepuestoRepository;
import com.autorespuestos.demo.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MensajeService {
    private final MensajeRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final RepuestoRepository repuestoRepository;

    public MensajeService(MensajeRepository mensajeRepository, UsuarioRepository usuarioRepository, RepuestoRepository repuestoRepository) {
        this.mensajeRepository = mensajeRepository;
        this.usuarioRepository = usuarioRepository;
        this.repuestoRepository = repuestoRepository;
    }

    public Repuesto contactarVendedor(Long repuestoId, Long remitenteId, String contenido) {
        Repuesto repuesto = repuestoRepository.findById(repuestoId).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
        if (repuesto.getVendedor().getId().equals(remitenteId)) {
            throw new IllegalArgumentException("No puedes enviarte un mensaje a ti mismo");
        }
        enviar(repuestoId, remitenteId, repuesto.getVendedor().getId(), contenido);
        return repuesto;
    }

    public void enviar(Long repuestoId, Long remitenteId, Long destinatarioId, String contenido) {
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacío");
        }
        if (contenido.length() > 1000) {
            throw new IllegalArgumentException("El mensaje no puede superar 1000 caracteres");
        }
        Repuesto repuesto = repuestoRepository.findById(repuestoId).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
        Usuario remitente = usuarioRepository.findById(remitenteId).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Usuario destinatario = usuarioRepository.findById(destinatarioId).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        mensajeRepository.save(new Mensaje(repuesto, remitente, destinatario, contenido));
    }

    public List<Mensaje> listarHilo(Long repuestoId, Long usuarioId, Long contraparteId) {
        List<Mensaje> hilo = mensajeRepository.buscarHilo(repuestoId, usuarioId, contraparteId);
        hilo.stream()
                .filter(m -> m.getDestinatario().getId().equals(usuarioId) && !m.isLeido())
                .forEach(m -> {
                    m.setLeido(true);
                    mensajeRepository.save(m);
                });
        return hilo;
    }

    public static class HiloResumen {
        public Long repuestoId;
        public String repuestoNombre;
        public Long contraparteId;
        public String contraparteNombre;
        public String ultimoMensaje;
        public java.time.LocalDateTime fecha;
        public long noLeidos;
    }

    public List<HiloResumen> listarBandeja(Long usuarioId) {
        List<Mensaje> mensajes = mensajeRepository.buscarPorUsuario(usuarioId);
        Map<String, HiloResumen> hilos = new LinkedHashMap<>();
        for (Mensaje m : mensajes) {
            boolean esRemitente = m.getRemitente().getId().equals(usuarioId);
            Usuario contraparte = esRemitente ? m.getDestinatario() : m.getRemitente();
            String clave = m.getRepuesto().getId() + "-" + contraparte.getId();
            HiloResumen resumen = hilos.get(clave);
            if (resumen == null) {
                resumen = new HiloResumen();
                resumen.repuestoId = m.getRepuesto().getId();
                resumen.repuestoNombre = m.getRepuesto().getNombre();
                resumen.contraparteId = contraparte.getId();
                resumen.contraparteNombre = contraparte.getNombreCompleto();
                resumen.ultimoMensaje = m.getContenido();
                resumen.fecha = m.getFecha();
                resumen.noLeidos = 0;
                hilos.put(clave, resumen);
            }
            if (!esRemitente && !m.isLeido()) {
                resumen.noLeidos++;
            }
        }
        List<HiloResumen> lista = new ArrayList<>(hilos.values());
        lista.sort(Comparator.comparing((HiloResumen h) -> h.fecha).reversed());
        return lista;
    }

    public long contarNoLeidos(Long usuarioId) {
        if (usuarioId == null) return 0;
        return mensajeRepository.countByDestinatarioIdAndLeidoFalse(usuarioId);
    }
}
