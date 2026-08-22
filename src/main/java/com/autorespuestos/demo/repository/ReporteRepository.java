package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {
    List<Reporte> findAllByOrderByFechaDesc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Reporte r set r.repuesto = null where r.repuesto.id = :repuestoId")
    void desvincularRepuesto(@Param("repuestoId") Long repuestoId);
}
