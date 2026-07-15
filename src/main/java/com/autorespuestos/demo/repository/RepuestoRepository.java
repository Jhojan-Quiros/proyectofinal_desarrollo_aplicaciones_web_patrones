package com.autorespuestos.demo.repository;

import com.autorespuestos.demo.model.Repuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {
    List<Repuesto> findByVendedorId(Long vendedorId);

    @Query("""
            select distinct r
            from Repuesto r
            left join r.compatibilidades c
            where r.activa = true
              and (:texto is null or :texto = '' or lower(r.nombre) like lower(concat('%', :texto, '%')) or lower(r.descripcion) like lower(concat('%', :texto, '%')))
              and (:categoriaId is null or r.categoria.id = :categoriaId)
              and (:marca is null or (lower(c.marca) = lower(:marca) and lower(c.modelo) = lower(:modelo) and :anio between c.anioDesde and c.anioHasta))
            """)
    List<Repuesto> buscar(@Param("texto") String texto,
                          @Param("categoriaId") Long categoriaId,
                          @Param("marca") String marca,
                          @Param("modelo") String modelo,
                          @Param("anio") Integer anio);
}
