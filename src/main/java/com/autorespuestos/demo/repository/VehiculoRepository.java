package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Vehiculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {
    Optional<Vehiculo> findByIdAndUsuarioId(Long id, Long usuarioId);
}
