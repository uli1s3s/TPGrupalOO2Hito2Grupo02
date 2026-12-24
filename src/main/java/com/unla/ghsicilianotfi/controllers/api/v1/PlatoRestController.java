
package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.PlatoFormDTO;
import com.unla.ghsicilianotfi.dtos.ReporteRentabilidadPlatoDTO;
import com.unla.ghsicilianotfi.dtos.RankingPlatoDTO;
import com.unla.ghsicilianotfi.services.implementation.PlatoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.ExampleObject;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    // EJEMPLOS PARA SWAGGER
    // ==========================================

    private static final String EJEMPLO_PLATO = """
            {
              "idPlato": 11,
              "nombre": "Pizza muzzarella",
              "precioVenta": 12000.00,
              "costoProduccion": 6500.00,
              "idUnidad": 6,
              "nombreUnidad": "Food Truck Central",
              "activo": true
            }
            """;

    private static final String EJEMPLO_PLATO_INACTIVO = """
            {
              "idPlato": 11,
              "nombre": "Pizza muzzarella",
              "precioVenta": 12000.00,
              "costoProduccion": 6500.00,
              "idUnidad": 6,
              "nombreUnidad": "Food Truck Central",
              "activo": false
            }
            """;

    private static final String EJEMPLO_LISTA_PLATOS = """
            [
              {
                "idPlato": 11,
                "nombre": "Pizza muzzarella",
                "precioVenta": 12000.00,
                "costoProduccion": 6500.00,
                "idUnidad": 6,
                "nombreUnidad": "Food Truck Central",
                "activo": true
              }
            ]
            """;

    private static final String EJEMPLO_ERROR_GET_404 = """
            {
              "timestamp": "2026-12-16T10:30:00",
              "status": 404,
              "error": "Not Found",
              "mensaje": "No se encontraron platos que coincidan con el ID y los filtros indicados."
            }
            """;

    // ==========================================
    // GET - CONSULTAR PLATOS CON 5 FILTROS
    // ==========================================

    @Operation(
            summary = "Consultar platos con filtros",
            description = "Consulta los platos registrados. "
                    + "Permite combinar hasta cinco filtros opcionales: "
                    + "ID, nombre, unidad de venta, estado y precio máximo."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Consulta realizada correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = PlatoFormDTO.class
                                    )
                            ),
                            examples = @ExampleObject(
                                    name = "Lista de platos",
                                    value = EJEMPLO_LISTA_PLATOS
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parámetros de consulta inválidos",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Plato no encontrado para el ID y filtros indicados",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = Map.class
                            ),
                            examples = @ExampleObject(
                                    name = "ID sin coincidencias",
                                    value = EJEMPLO_ERROR_GET_404
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content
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

    @Operation(
            summary = "Consultar rentabilidad de platos",
            description = "Devuelve la rentabilidad de los platos registrados, ordenada por "
                    + "ganancia histórica. "
                    + "La rentabilidad unitaria usa el precio y costo actuales; "
                    + "los totales históricos usan los valores guardados en cada pedido."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reporte de rentabilidad obtenido correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = ReporteRentabilidadPlatoDTO.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Rango de fechas inválido o ID de unidad no positivo",
                    content = @Content
            ),
    })
    @GetMapping(value = "/rentabilidad", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ReporteRentabilidadPlatoDTO>> consultarRentabilidad(
            @Parameter(description = "Fecha inicial inclusiva del período", example = "2026-11-01")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @Parameter(description = "Fecha final inclusiva del período", example = "2026-11-30")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta,

            @Parameter(description = "Filtra los resultados por unidad de venta", example = "6")
            @RequestParam(required = false)
            Long idUnidad) {
        return ResponseEntity.ok(
                platoService.consultarRentabilidadApi(desde, hasta, idUnidad));
    }

    @Operation(
            summary = "Consultar ranking de ventas de platos",
            description = "Devuelve los platos ordenados por cantidad vendida. "
                    + "Permite combinar filtros por rango de fechas y unidad de venta."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Ranking de ventas obtenido correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = RankingPlatoDTO.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "desde no puede ser mayor que hasta o el ID de unidad no es positivo",
                    content = @Content
            )
    })
    @GetMapping(value = "/ranking-ventas", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<RankingPlatoDTO>> consultarRankingVentas(
            @Parameter(description = "Fecha inicial inclusiva del período", example = "2026-12-01")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @Parameter(description = "Fecha final inclusiva del período", example = "2026-12-31")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta,

            @Parameter(description = "Filtra el ranking por unidad de venta", example = "6")
            @RequestParam(required = false)
            Long idUnidad) {
        return ResponseEntity.ok(
                platoService.consultarRankingVentasApi(desde, hasta, idUnidad));
    }

    // ==========================================
    // DTO DE ENTRADA - PLATO
    // ==========================================

    public record PlatoRequest(

            @NotBlank(message = "Debe indicar el nombre del plato")
            @Size(
                    max = 100,
                    message = "El nombre no puede superar 100 caracteres"
            )
            @Schema(example = "Pizza muzzarella")
            String nombre,

            @NotNull(message = "Debe indicar el precio de venta")
            @DecimalMin(
                    value = "0.0",
                    message = "El precio no puede ser negativo"
            )
            @Digits(integer = 10, fraction = 2)
            @Schema(example = "12000.00")
            BigDecimal precioVenta,

            @NotNull(message = "Debe indicar el costo de producción")
            @DecimalMin(
                    value = "0.0",
                    message = "El costo no puede ser negativo"
            )
            @Digits(integer = 10, fraction = 2)
            @Schema(example = "6500.00")
            BigDecimal costoProduccion,

            @NotNull(message = "Debe indicar la unidad de venta")
            @Positive(message = "El ID de unidad debe ser positivo")
            @Schema(example = "6")
            Long idUnidad

    ) {}

    // ==========================================
    // POST - REGISTRAR PLATO
    // ==========================================

    @Operation(
            summary = "Registrar un plato",
            description = "Crea un plato asociado a una unidad de venta. "
                    + "El nuevo plato se registra activo."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Plato creado correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PlatoFormDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Plato creado",
                                    value = EJEMPLO_PLATO
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Unidad de venta inexistente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(
                                    name = "Unidad inexistente",
                                    value = """
                                            {
                                              "timestamp": "2026-12-24T12:00:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "mensaje": "No existe la unidad de venta con ID 999"
                                            }
                                            """
                            )
                    )
            )
    })
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<PlatoFormDTO> crearPlato(
            @Valid @RequestBody PlatoRequest request) {

        PlatoFormDTO datos = convertirRequest(request);

        PlatoFormDTO creado = platoService.crearPlatoApi(datos);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(creado);
    }

    // ==========================================
    // PUT - ACTUALIZAR PLATO
    // ==========================================

    @Operation(
            summary = "Actualizar un plato",
            description = "Modifica el nombre, precio, costo y unidad "
                    + "de venta de un plato existente. "
                    + "Conserva su estado activo o inactivo."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Plato actualizado correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PlatoFormDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Plato actualizado",
                                    value = EJEMPLO_PLATO
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Plato o unidad inexistente",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Cambio de unidad incompatible con pedidos históricos",
                    content = @Content
            )
    })
    @PutMapping(
            value = "/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<PlatoFormDTO> actualizarPlato(

            @Parameter(
                    description = "ID del plato",
                    example = "11"
            )
            @PathVariable("id")
            Long idPlato,

            @Valid @RequestBody PlatoRequest request) {

        PlatoFormDTO datos = convertirRequest(request);

        PlatoFormDTO actualizado =
                platoService.actualizarPlatoApi(idPlato, datos);

        return ResponseEntity.ok(actualizado);
    }

    // ==========================================
    // PATCH - DAR DE BAJA LOGICA UN PLATO
    // ==========================================

    @Operation(
            summary = "Dar de baja lógica un plato",
            description = "Desactiva un plato utilizando únicamente su ID. "
                    + "No elimina el registro de la base de datos "
                    + "ni modifica sus pedidos históricos."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Plato dado de baja lógicamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PlatoFormDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Plato desactivado",
                                    value = EJEMPLO_PLATO_INACTIVO
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "ID del plato inválido",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Plato no encontrado",
                    content = @Content
            )
    })
    @PatchMapping(
            value = "/{id}/desactivar",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<PlatoFormDTO> desactivarPlato(

            @Parameter(
                    description = "ID del plato a desactivar",
                    example = "11"
            )
            @PathVariable("id") Long idPlato) {

        PlatoFormDTO actualizado =
                platoService.cambiarEstadoPlatoApi(idPlato, false);

        return ResponseEntity.ok(actualizado);
    }

    // ==========================================
    // PATCH - REACTIVAR UN PLATO
    // ==========================================

    @Operation(
            summary = "Reactivar un plato",
            description = "Reactiva un plato utilizando únicamente su ID. "
                    + "El plato vuelve a quedar disponible como activo."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Plato reactivado correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PlatoFormDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Plato reactivado",
                                    value = EJEMPLO_PLATO
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "ID del plato inválido",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Plato no encontrado",
                    content = @Content
            )
    })
    @PatchMapping(
            value = "/{id}/activar",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<PlatoFormDTO> activarPlato(

            @Parameter(
                    description = "ID del plato a reactivar",
                    example = "11"
            )
            @PathVariable("id") Long idPlato) {

        PlatoFormDTO actualizado =
                platoService.cambiarEstadoPlatoApi(idPlato, true);

        return ResponseEntity.ok(actualizado);
    }

    // ==========================================
    // DELETE - ELIMINAR PLATO FISICAMENTE
    // ==========================================

    @Operation(
            summary = "Eliminar un plato",
            description = "Elimina físicamente un plato solo cuando "
                    + "no tiene detalles de pedidos asociados. "
                    + "Si tiene historial de ventas, devuelve 409."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Plato eliminado correctamente",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "ID inválido",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Plato inexistente",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "El plato tiene pedidos históricos",
                    content = @Content
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPlato(

            @Parameter(
                    description = "ID del plato",
                    example = "11"
            )
            @PathVariable("id")
            Long idPlato) {

        platoService.eliminarPlatoApi(idPlato);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // CONVERTIR REQUEST A DTO DEL SERVICIO
    // ==========================================

    private PlatoFormDTO convertirRequest(PlatoRequest request) {

        PlatoFormDTO datos = new PlatoFormDTO();

        datos.setNombre(request.nombre());
        datos.setPrecioVenta(request.precioVenta());
        datos.setCostoProduccion(request.costoProduccion());
        datos.setIdUnidad(request.idUnidad());

        return datos;
    }
}