package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreo(String correo);

    @Query("select distinct u from Usuario u join u.roles r where r.nombre = :rol")
    List<Usuario> buscarPorRol(@Param("rol") String rol);
}
