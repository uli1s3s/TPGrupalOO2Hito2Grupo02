package com.unla.ghsicilianotfi.repositories;

import com.unla.ghsicilianotfi.entities.Festival;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IFestivalRepository extends JpaRepository<Festival, Long> {

    @Override
    @EntityGraph(attributePaths = {"costos", "unidades", "unidades.responsable"})
    List<Festival> findAll();

    @EntityGraph(attributePaths = {"costos", "unidades", "unidades.responsable"})
    List<Festival> findByActivoTrue();

    @EntityGraph(attributePaths = {"costos", "unidades", "unidades.responsable"})
    List<Festival> findByActivoTrueOrderByFechaInicioDesc();

    @EntityGraph(attributePaths = {"costos", "unidades", "unidades.responsable"})
    @Query("""
            select festival
            from Festival festival
            where (:onlyActive = false or festival.activo = true)
              and (:fechaDesde is null or festival.fechaFin >= :fechaDesde)
              and (:fechaHasta is null or festival.fechaInicio <= :fechaHasta)
            order by festival.fechaInicio desc, festival.nombre asc
            """)
    List<Festival> buscarConFiltros(
            @org.springframework.data.repository.query.Param("onlyActive") boolean onlyActive,
            @org.springframework.data.repository.query.Param("fechaDesde") LocalDate fechaDesde,
            @org.springframework.data.repository.query.Param("fechaHasta") LocalDate fechaHasta);

    @Override
    @EntityGraph(attributePaths = {"costos", "unidades", "unidades.responsable"})
    Optional<Festival> findById(Long id);

    @Query("""
            select f.idFestival as idFestival,
                   f.nombre as nombre,
                   coalesce(sum(detalle.cantidad * plato.precioVenta), 0.0) as facturacion
            from Festival f
            left join f.pedidos pedido
            left join pedido.detalles detalle
            left join detalle.plato plato
            group by f.idFestival, f.nombre
            order by coalesce(sum(detalle.cantidad * plato.precioVenta), 0.0) desc,
                     f.nombre asc,
                     f.idFestival asc
            """)
    List<FestivalFacturacionProjection> findFacturacionPorFestival();
}
