package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    Optional<Categoria> findByNombre(String nombre);

    List<Categoria> findByActivaTrueOrderByNombre();
}
