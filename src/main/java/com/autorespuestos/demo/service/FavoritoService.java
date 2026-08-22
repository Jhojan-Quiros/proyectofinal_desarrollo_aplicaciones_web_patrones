package com.autorespuestos.demo.service;

import com.autorespuestos.demo.model.Favorito;
import com.autorespuestos.demo.model.Repuesto;
import com.autorespuestos.demo.model.Usuario;
import com.autorespuestos.demo.repository.FavoritoRepository;
import com.autorespuestos.demo.repository.RepuestoRepository;
import com.autorespuestos.demo.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FavoritoService {
    private final FavoritoRepository favoritoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RepuestoRepository repuestoRepository;

    public FavoritoService(FavoritoRepository favoritoRepository, UsuarioRepository usuarioRepository, RepuestoRepository repuestoRepository) {
        this.favoritoRepository = favoritoRepository;
        this.usuarioRepository = usuarioRepository;
        this.repuestoRepository = repuestoRepository;
    }

    public boolean estaEnFavoritos(Long usuarioId, Long repuestoId) {
        return usuarioId != null && favoritoRepository.existsByUsuarioIdAndRepuestoId(usuarioId, repuestoId);
    }

    public boolean alternar(Long usuarioId, Long repuestoId) {
        var existente = favoritoRepository.findByUsuarioIdAndRepuestoId(usuarioId, repuestoId);
        if (existente.isPresent()) {
            favoritoRepository.delete(existente.get());
            return false;
        }
        Usuario usuario = usuarioRepository.findById(usuarioId).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Repuesto repuesto = repuestoRepository.findById(repuestoId).orElseThrow(() -> new IllegalArgumentException("Repuesto no encontrado"));
        favoritoRepository.save(new Favorito(usuario, repuesto));
        return true;
    }

    public void quitar(Long usuarioId, Long repuestoId) {
        favoritoRepository.findByUsuarioIdAndRepuestoId(usuarioId, repuestoId).ifPresent(favoritoRepository::delete);
    }

    public void quitarPorId(Long usuarioId, Long favoritoId) {
        Favorito favorito = favoritoRepository.findById(favoritoId).orElseThrow(() -> new IllegalArgumentException("Favorito no encontrado"));
        if (!favorito.getUsuario().getId().equals(usuarioId)) throw new IllegalArgumentException("Este favorito no te pertenece");
        favoritoRepository.delete(favorito);
    }

    public List<Favorito> listar(Long usuarioId) {
        return favoritoRepository.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public Set<Long> idsFavoritos(Long usuarioId) {
        if (usuarioId == null) return Set.of();
        return listar(usuarioId).stream()
                .map(f -> f.getRepuesto().getId())
                .collect(Collectors.toSet());
    }
}
