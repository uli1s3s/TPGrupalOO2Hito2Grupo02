package com.unla.ghsicilianotfi.repositories;

import com.unla.ghsicilianotfi.entities.Plato;
import com.unla.ghsicilianotfi.dtos.PlatoEstrellaDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Repository
public interface IPlatoRepository extends JpaRepository<Plato, Long> {

    List<Plato> findByUnidadVenta_Responsable_NombreOrderByNombreAsc(String nombreResponsable);

    @Query("""
            select plato.idPlato as idPlato,
                   plato.nombre as nombre,
                   unidad.nombreComercial as nombreUnidad,
                   plato.precioVenta as precioVenta,
                   plato.costoProduccion as costoProduccion,
                   coalesce(sum(detalle.cantidad), 0) as cantidadVendida,
                   coalesce(sum(detalle.cantidad * detalle.precioUnitario), 0.0) as facturacionTotal,
                   coalesce(sum(detalle.cantidad * detalle.costoUnitario), 0.0) as costoTotal,
                   plato.activo as activo
            from Plato plato
            join plato.unidadVenta unidad
            left join DetallePedido detalle on detalle.plato = plato
            where unidad.responsable.nombre = :nombreResponsable
            group by plato.idPlato, plato.nombre, unidad.nombreComercial,
                     plato.precioVenta, plato.costoProduccion, plato.activo
            order by coalesce(sum(detalle.cantidad * (detalle.precioUnitario - detalle.costoUnitario)), 0.0) desc,
                     (plato.precioVenta - plato.costoProduccion) desc,
                     plato.nombre asc
            """)
    List<PlatoRentabilidadProjection> buscarRentabilidadPorResponsable(
            @Param("nombreResponsable") String nombreResponsable);

    @Query("""
            select plato.idPlato as idPlato,
                   plato.nombre as nombre,
                   unidad.nombreComercial as nombreUnidad,
                   plato.precioVenta as precioVenta,
                   plato.costoProduccion as costoProduccion,
                   coalesce(sum(detalle.cantidad), 0) as cantidadVendida,
                   coalesce(sum(detalle.cantidad * detalle.precioUnitario), 0.0) as facturacionTotal,
                   coalesce(sum(detalle.cantidad * detalle.costoUnitario), 0.0) as costoTotal,
                   plato.activo as activo
            from Plato plato
            join plato.unidadVenta unidad
            left join DetallePedido detalle on detalle.plato = plato
                 and (:desde is null or detalle.pedido.fechaPedido >= :desde)
                 and (:hasta is null or detalle.pedido.fechaPedido <= :hasta)
            where (:idUnidad is null or unidad.idUnidad = :idUnidad)
            group by plato.idPlato, plato.nombre, unidad.nombreComercial,
                     plato.precioVenta, plato.costoProduccion, plato.activo
            order by coalesce(sum(detalle.cantidad * (detalle.precioUnitario - detalle.costoUnitario)), 0.0) desc,
                     (plato.precioVenta - plato.costoProduccion) desc,
                     plato.nombre asc
            """)
    List<PlatoRentabilidadProjection> buscarRentabilidadApi(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("idUnidad") Long idUnidad);

    @Query("""
            select plato.idPlato as idPlato,
                   plato.nombre as nombre,
                   unidad.nombreComercial as nombreUnidad,
                   sum(detalle.cantidad) as cantidadVendida,
                   sum(detalle.cantidad * detalle.precioUnitario) as facturacion
            from DetallePedido detalle
            join detalle.plato plato
            join plato.unidadVenta unidad
            where (:desde is null or detalle.pedido.fechaPedido >= :desde)
              and (:hasta is null or detalle.pedido.fechaPedido <= :hasta)
              and (:idUnidad is null or unidad.idUnidad = :idUnidad)
            group by plato.idPlato, plato.nombre, unidad.nombreComercial
            order by sum(detalle.cantidad) desc,
                     sum(detalle.cantidad * detalle.precioUnitario) desc,
                     plato.nombre asc
            """)
    List<PlatoRankingProjection> buscarRankingVentasApi(
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("idUnidad") Long idUnidad);

    @EntityGraph(attributePaths = "unidadVenta")
    List<Plato> findByActivoTrue();

    @Query("""
            SELECT new com.unla.ghsicilianotfi.dtos.PlatoEstrellaDTO(
                plato.unidadVenta.idUnidad,
                plato.idPlato,
                SUM(detalle.cantidad)
            )
            FROM DetallePedido detalle
            JOIN detalle.plato plato
            WHERE plato.unidadVenta.idUnidad IN :idsUnidades
            GROUP BY plato.unidadVenta.idUnidad, plato.idPlato
            ORDER BY plato.unidadVenta.idUnidad ASC,
                     SUM(detalle.cantidad) DESC,
                     plato.nombre ASC
            """)
    List<PlatoEstrellaDTO> buscarPlatosMasVendidosPorUnidad(
            @Param("idsUnidades") Set<Long> idsUnidades);

    // ==========================================
    // HITO 3 - BUSCAR PLATOS CON FILTROS
    // ==========================================

    @Query("""
            SELECT plato
            FROM Plato plato
            JOIN FETCH plato.unidadVenta unidad
            WHERE (:idPlato IS NULL OR plato.idPlato = :idPlato)
              AND (:nombre IS NULL OR LOWER(plato.nombre)
                   LIKE LOWER(CONCAT('%', :nombre, '%')))
              AND (:idUnidad IS NULL OR unidad.idUnidad = :idUnidad)
              AND (:activo IS NULL OR plato.activo = :activo)
              AND (:precioMaximo IS NULL OR plato.precioVenta <= :precioMaximo)
            ORDER BY plato.nombre ASC
            """)
    List<Plato> buscarPlatosApi(
            @Param("idPlato") Long idPlato,
            @Param("nombre") String nombre,
            @Param("idUnidad") Long idUnidad,
            @Param("activo") Boolean activo,
            @Param("precioMaximo") Double precioMaximo
    );


    // HITO 3 - Verificar si un plato tiene pedidos históricos

    @Query("""
            SELECT COUNT(detalle)
            FROM DetallePedido detalle
            WHERE detalle.plato.idPlato = :idPlato
            """)
    long contarDetallesPorPlato(
            @Param("idPlato") Long idPlato
    );

}