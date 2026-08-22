package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {
    @Query("""
            select m from Mensaje m
            where m.remitente.id = :usuarioId or m.destinatario.id = :usuarioId
            order by m.fecha desc
            """)
    List<Mensaje> buscarPorUsuario(@Param("usuarioId") Long usuarioId);

    @Query("""
            select m from Mensaje m
            where m.repuesto.id = :repuestoId
              and ((m.remitente.id = :usuarioId and m.destinatario.id = :contraparteId)
                or (m.remitente.id = :contraparteId and m.destinatario.id = :usuarioId))
            order by m.fecha asc
            """)
    List<Mensaje> buscarHilo(@Param("repuestoId") Long repuestoId, @Param("usuarioId") Long usuarioId, @Param("contraparteId") Long contraparteId);

    long countByDestinatarioIdAndLeidoFalse(Long destinatarioId);
}
