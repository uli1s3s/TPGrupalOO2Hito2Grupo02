
package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.PlatoFormDTO;
import com.unla.ghsicilianotfi.services.implementation.PlatoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ArraySchema;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/platos")
@Tag(
        name = "Hito 3 - Platos",
        description = "Consulta y administración de platos de Epicentro Gourmet"
)
public class PlatoRestController {

    private final PlatoService platoService;

    public PlatoRestController(PlatoService platoService) {
        this.platoService = platoService;
    }

    // ==========================================
    // GET - CONSULTAR PLATOS CON 5 FILTROS
    // ==========================================

    @Operation(
            summary = "Consultar platos con filtros",
            description = "Consulta los platos registrados. "
                    + "Permite combinar hasta cinco filtros opcionales: "
                    + "ID, nombre, unidad de venta, estado y precio máximo."
    )
    @ApiResponses(value = {

            @ApiResponse(
                    responseCode = "200",
                    description = "Consulta realizada correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = PlatoFormDTO.class
                                    )
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Parámetros de consulta inválidos"
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "Plato no encontrado para el ID y filtros indicados"
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor"
            )
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> consultarPlatos(

            @Parameter(
                    description = "ID del plato",
                    example = "11"
            )
            @RequestParam(required = false)
            Long idPlato,

            @Parameter(
                    description = "Nombre o parte del nombre del plato",
                    example = "Pizza"
            )
            @RequestParam(required = false)
            String nombre,

            @Parameter(
                    description = "ID de la unidad de venta",
                    example = "6"
            )
            @RequestParam(required = false)
            Long idUnidad,

            @Parameter(
                    description = "Estado del plato: true o false",
                    example = "true"
            )
            @RequestParam(required = false)
            Boolean activo,

            @Parameter(
                    description = "Precio de venta máximo",
                    example = "15000"
            )
            @RequestParam(required = false)
            Double precioMaximo) {

        List<PlatoFormDTO> platos = platoService.consultarPlatosApi(
                idPlato,
                nombre,
                idUnidad,
                activo,
                precioMaximo
        );

        // Cuando se consulta un ID específico sin coincidencias
        if (idPlato != null && platos.isEmpty()) {

            Map<String, Object> error = new LinkedHashMap<>();

            error.put("timestamp", LocalDateTime.now());
            error.put("status", 404);
            error.put("error", "Not Found");
            error.put(
                    "mensaje",
                    "No se encontraron platos que coincidan "
                            + "con el ID y los filtros indicados."
            );

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(error);
        }

        return ResponseEntity.ok(platos);
    }
}
