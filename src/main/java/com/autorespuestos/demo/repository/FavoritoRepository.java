package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Favorito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, Long> {
    List<Favorito> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

    List<Favorito> findByRepuestoId(Long repuestoId);

    Optional<Favorito> findByUsuarioIdAndRepuestoId(Long usuarioId, Long repuestoId);

    boolean existsByUsuarioIdAndRepuestoId(Long usuarioId, Long repuestoId);
}
