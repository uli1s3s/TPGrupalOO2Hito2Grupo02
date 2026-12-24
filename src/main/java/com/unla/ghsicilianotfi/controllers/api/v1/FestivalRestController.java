package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.FestivalFormDTO;
import com.unla.ghsicilianotfi.services.ResultadoEliminacionFestival;
import com.unla.ghsicilianotfi.services.IFestivalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/festivales")
@Tag(name = "Festivales", description = "Consulta de festivales")
public class FestivalRestController {

    private final IFestivalService festivalService;

    public FestivalRestController(IFestivalService festivalService) {
        this.festivalService = festivalService;
    }

    @Operation(
            summary = "Listar festivales",
            description = "Obtiene los festivales registrados, incluyendo su estado, costos y unidades asociadas. "
                    + "Permite combinar los filtros opcionales onlyActive, fechaDesde y fechaHasta. "
                    + "onlyActive=true devuelve solo activos; false devuelve activos e inactivos."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Listado de festivales obtenido exitosamente",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = FestivalFormDTO.class)
                    ))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "fechaDesde no puede ser mayor que fechaHasta"
            )
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<FestivalFormDTO>> getFestivales(
            @Parameter(description = "Si es true devuelve solo festivales activos; false devuelve todos", example = "false")
            @RequestParam(name = "onlyActive", defaultValue = "false") boolean onlyActive,
            @Parameter(description = "Fecha inicial inclusiva del período", example = "2026-12-01")
            @RequestParam(name = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @Parameter(description = "Fecha final inclusiva del período", example = "2026-12-31")
            @RequestParam(name = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta) {
        List<FestivalFormDTO> festivales =
                festivalService.filtrar(onlyActive, fechaDesde, fechaHasta);
        return ResponseEntity.ok(festivales);
    }

    @Operation(
            summary = "Obtener un festival por ID",
            description = "Obtiene el detalle de un festival, incluyendo su estado, costos y unidades asociadas."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Festival encontrado",
                    content = @Content(schema = @Schema(implementation = FestivalFormDTO.class))
            ),
            @ApiResponse(responseCode = "404", description = "No se encontró un festival con el ID indicado")
    })
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<FestivalFormDTO> getFestivalById(
            @Parameter(description = "Identificador único del festival", example = "1")
            @PathVariable(name = "id") Long id) {
        return festivalService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Dar de alta un festival",
            description = "Crea un festival con sus costos y unidades asociadas. El ID se genera automáticamente."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Festival creado correctamente",
                    content = @Content(schema = @Schema(implementation = FestivalFormDTO.class))
            ),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o referencias a unidades inexistentes"),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad en la base de datos")
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<FestivalFormDTO> crearFestival(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos del festival. No se debe enviar idFestival; la base de datos lo genera.",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = FestivalFormDTO.class),
                            examples = @ExampleObject(
                                    name = "Nuevo festival",
                                    value = """
                                            {
                                              "nombre": "Festival de Verano",
                                              "temporada": "2026",
                                              "fechaInicio": "2026-12-20",
                                              "fechaFin": "2026-12-31",
                                              "activo": true,
                                              "costos": [
                                                {
                                                  "tipoCosto": "POR_SUPERFICIE",
                                                  "tipoUnidadAplicable": "TODAS",
                                                  "monto": 1500.00,
                                                  "aplicar": true
                                                }
                                              ],
                                              "idUnidades": []
                                            }
                                            """
                            )
                    )
            )
            @RequestBody @Valid FestivalFormDTO datos) {
        datos.setIdFestival(null);
        FestivalFormDTO creado = festivalService.guardar(datos);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(
            summary = "Desactivar un festival",
            description = "Marca como inactivo un festival que se encuentra activo."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Festival desactivado correctamente"),
            @ApiResponse(responseCode = "400", description = "El festival ya se encuentra inactivo"),
            @ApiResponse(responseCode = "404", description = "No se encontró un festival con el ID indicado")
    })
    @PatchMapping("/{id}/baja")
    public ResponseEntity<String> desactivarFestival(
            @Parameter(description = "Identificador único del festival", example = "1")
            @PathVariable(name = "id") Long id) {
        if (festivalService.desactivar(id)) {
            return ResponseEntity.ok("Festival desactivado correctamente");
        }
        return ResponseEntity.notFound().build();
    }

    @Operation(
            summary = "Activar un festival",
            description = "Marca como activo un festival que se encuentra inactivo."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Festival activado correctamente"),
            @ApiResponse(responseCode = "400", description = "El festival ya se encuentra activo"),
            @ApiResponse(responseCode = "404", description = "No se encontró un festival con el ID indicado")
    })
    @PatchMapping("/{id}/alta")
    public ResponseEntity<String> activarFestival(
            @Parameter(description = "Identificador único del festival", example = "1")
            @PathVariable(name = "id") Long id) {
        if (festivalService.activar(id)) {
            return ResponseEntity.ok("Festival activado correctamente");
        }
        return ResponseEntity.notFound().build();
    }

    @Operation(
            summary = "Eliminar físicamente un festival",
            description = "Elimina el festival y sus costos si no tiene pedidos asociados. "
                    + "No se puede borrar un festival que tenga historial de pedidos."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Festival eliminado correctamente"),
            @ApiResponse(responseCode = "404", description = "No se encontró un festival con el ID indicado"),
            @ApiResponse(responseCode = "409", description = "El festival tiene pedidos asociados y no puede eliminarse")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarFestival(
            @Parameter(description = "Identificador único del festival", example = "1")
            @PathVariable(name = "id") Long id) {
        ResultadoEliminacionFestival resultado = festivalService.eliminarConResultado(id);
        if (resultado == ResultadoEliminacionFestival.ELIMINADO) {
            return ResponseEntity.ok("Festival eliminado correctamente");
        }
        if (resultado == ResultadoEliminacionFestival.NO_ENCONTRADO) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("No se puede eliminar un festival que tiene pedidos asociados");
    }
}
