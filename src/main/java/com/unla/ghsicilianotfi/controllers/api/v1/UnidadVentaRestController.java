package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.entities.FoodTruck;
import com.unla.ghsicilianotfi.entities.PuestoDesmontable;
import com.unla.ghsicilianotfi.entities.UnidadVenta;
import com.unla.ghsicilianotfi.services.IUnidadVentaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/unidades-venta")
@Tag(
        name = "Unidades de Venta",
        description = "Alta, consulta, modificacion y baja de unidades de venta (Food Trucks y Puestos Desmontables)"
)
public class UnidadVentaRestController {

    private final IUnidadVentaService unidadVentaService;

    public UnidadVentaRestController(IUnidadVentaService unidadVentaService) {
        this.unidadVentaService = unidadVentaService;
    }

    // ==========================================
    // DTO DE RESPUESTA
    // ==========================================

    public record UnidadVentaRespuesta(
            Long idUnidad,
            String codigoUnico,
            String nombreComercial,
            String tipo,
            Float superficieM2,
            // Solo Food Truck (null si es puesto)
            String patente,
            Boolean electricidad,
            // Solo Puesto Desmontable (null si es food truck)
            Integer cantidadCarpas,
            Integer tiempoMontajeMinutos
    ) {}

    // ==========================================
    // GET - LISTAR TODAS LAS UNIDADES
    // ==========================================

    @Operation(
            summary = "Listar unidades de venta",
            description = "Devuelve todas las unidades de venta registradas, sean Food Trucks o Puestos Desmontables."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Listado obtenido correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = UnidadVentaRespuesta.class))
                    )
            )
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<UnidadVentaRespuesta>> listarUnidades() {

        List<UnidadVentaRespuesta> respuesta = unidadVentaService.listarUnidades()
                .stream()
                .map(this::convertirRespuesta)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // ==========================================
    // CONVERTIR ENTIDAD -> DTO
    // ==========================================

    private UnidadVentaRespuesta convertirRespuesta(UnidadVenta unidad) {

        String patente = null;
        Boolean electricidad = null;
        Integer cantidadCarpas = null;
        Integer tiempoMontajeMinutos = null;

        if (unidad instanceof FoodTruck foodTruck) {
            patente = foodTruck.getPatente();
            electricidad = foodTruck.getElectricidad();
        } else if (unidad instanceof PuestoDesmontable puesto) {
            cantidadCarpas = puesto.getCantidadCarpas();
            tiempoMontajeMinutos = puesto.getTiempoMontajeMinutos();
        }

        return new UnidadVentaRespuesta(
                unidad.getIdUnidad(),
                unidad.getCodigoUnico(),
                unidad.getNombreComercial(),
                unidad.getTipo(),
                unidad.getSuperficieM2(),
                patente,
                electricidad,
                cantidadCarpas,
                tiempoMontajeMinutos
        );
    }
}