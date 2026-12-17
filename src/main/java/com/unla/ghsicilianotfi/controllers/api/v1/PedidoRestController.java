
package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.DetallePedidoDTO;
import com.unla.ghsicilianotfi.dtos.RegistrarPedidoDTO;
import com.unla.ghsicilianotfi.entities.DetallePedido;
import com.unla.ghsicilianotfi.entities.Pedido;
import com.unla.ghsicilianotfi.entities.Usuario;
import com.unla.ghsicilianotfi.repositories.IUsuarioRepository;
import com.unla.ghsicilianotfi.services.implementation.PedidoService;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/pedidos")
@Tag(
        name = "Hito 3 - Pedidos",
        description = "Registro y consulta de pedidos de Epicentro Gourmet"
)
public class PedidoRestController {

    private final PedidoService pedidoService;

    public PedidoRestController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    // ==========================================
    // REPOSITORIO PARA VALIDAR ROL DEL USUARIO
    // ==========================================

    @Autowired
    private IUsuarioRepository usuarioRepository;

    // ==========================================
    // DTO DE ENTRADA
    // ==========================================

    public record PedidoRequest(

            @NotBlank(message = "Debe indicar el usuario del empleado")
            String username,

            @NotNull(message = "Debe indicar el festival")
            Long idFestival,

            @NotNull(message = "Debe indicar la unidad de venta")
            Long idUnidad,

            @NotEmpty(message = "Debe indicar al menos un plato")
            List<@NotNull DetallePedidoDTO> detalles

    ) {}

    // ==========================================
    // DTO DE RESPUESTA - DETALLE
    // ==========================================

    public record DetalleRespuesta(
            Long idPlato,
            String nombrePlato,
            int cantidad,
            double precioUnitario,
            double subtotal
    ) {}

    // ==========================================
    // DTO DE RESPUESTA - PEDIDO
    // ==========================================

    public record PedidoRespuesta(
            Long idPedido,
            LocalDate fechaPedido,
            Long idFestival,
            Long idUnidad,
            List<DetalleRespuesta> detalles,
            double total
    ) {}

    // ==========================================
    // POST - REGISTRAR PEDIDO
    // ==========================================

    @Operation(
            summary = "Registrar un pedido",
            description = "Registra un pedido con sus platos y cantidades. "
                    + "Verifica que el usuario indicado tenga rol EMPLEADO, "
                    + "que pertenezca a la unidad seleccionada, "
                    + "la disponibilidad de los platos "
                    + "y el estado de la caja."
    )
    @ApiResponses(value = {

            @ApiResponse(
                    responseCode = "201",
                    description = "Pedido registrado correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(
                                    implementation = PedidoRespuesta.class
                            ),
                            examples = @ExampleObject(
                                    name = "Pedido registrado",
                                    value = """
                                            {
                                              "idPedido": 204,
                                              "fechaPedido": "2026-11-24",
                                              "idFestival": 2,
                                              "idUnidad": 6,
                                              "detalles": [
                                                {
                                                  "idPlato": 11,
                                                  "nombrePlato": "Pizza muzzarella",
                                                  "cantidad": 20,
                                                  "precioUnitario": 11000,
                                                  "subtotal": 220000
                                                }
                                              ],
                                              "total": 220000
                                            }
                                            """
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o incumplimiento de reglas de negocio",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Error de validación",
                                    value = """
                                            {
                                              "timestamp": "2026-12-12T19:30:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "El empleado no tiene una unidad de venta asignada"
                                            }
                                            """
                            )
                    )
            ),

            // NUEVO - ERROR POR ROL NO PERMITIDO
            @ApiResponse(
                    responseCode = "403",
                    description = "El usuario indicado no tiene rol EMPLEADO",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Usuario sin rol empleado",
                                    value = """
                                            {
                                              "timestamp": "2026-12-17T00:00:00",
                                              "status": 403,
                                              "error": "Forbidden",
                                              "mensaje": "El usuario no tiene permisos para registrar pedidos. Esta operación es exclusiva de empleados.",
                                              "path": "/api/v1/pedidos"
                                            }
                                            """
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "409",
                    description = "Conflicto de integridad en la base de datos",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE
                    )
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content
            )
    })
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<PedidoRespuesta> registrarPedido(
            @Valid @RequestBody PedidoRequest request) {

        // Primero verificar que el usuario tenga rol EMPLEADO
        validarRolEmpleado(request.username());

        // Las validaciones del negocio siguen en PedidoService.
        RegistrarPedidoDTO datos = new RegistrarPedidoDTO();

        datos.setIdFestival(request.idFestival());
        datos.setIdUnidad(request.idUnidad());
        datos.setDetalles(request.detalles());

        // Reutilizar la lógica de registro del Hito 2
        Pedido pedido = pedidoService.registrarPedido(
                datos,
                request.username()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(pedido));
    }

    // ==========================================
    // GET - CONSULTAR PEDIDOS CON 5 FILTROS
    // ==========================================

    @Operation(
            summary = "Consultar pedidos con filtros",
            description = "Consulta pedidos por ID, festival, unidad "
                    + "de venta y rango de fechas. "
                    + "Los cinco parámetros son opcionales y combinables."
    )
    @ApiResponses(value = {

            @ApiResponse(
                    responseCode = "200",
                    description = "Pedidos consultados correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = PedidoRespuesta.class
                                    )
                            ),
                            examples = @ExampleObject(
                                    name = "Lista de pedidos",
                                    value = """
                                            [
                                              {
                                                "idPedido": 204,
                                                "fechaPedido": "2026-11-24",
                                                "idFestival": 2,
                                                "idUnidad": 6,
                                                "detalles": [
                                                  {
                                                    "idPlato": 11,
                                                    "nombrePlato": "Pizza muzzarella",
                                                    "cantidad": 20,
                                                    "precioUnitario": 11000,
                                                    "subtotal": 220000
                                                  }
                                                ],
                                                "total": 220000
                                              }
                                            ]
                                            """
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Parámetros de consulta inválidos",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Rango de fechas incorrecto",
                                    value = """
                                            {
                                              "timestamp": "2026-12-12T19:30:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "La fecha inicial no puede ser posterior a la fecha final."
                                            }
                                            """
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "No se encontraron pedidos que coincidan con el ID indicado",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Pedido no encontrado",
                                    value = """
                                            {
                                              "timestamp": "2026-12-12T19:30:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "mensaje": "No se encontraron pedidos que coincidan con el ID y los filtros indicados."
                                            }
                                            """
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
    @Transactional(readOnly = true)
    public ResponseEntity<?> listarPedidos(

            @Parameter(
                    description = "ID del pedido",
                    example = "204"
            )
            @RequestParam(required = false)
            Long idPedido,

            @Parameter(
                    description = "ID del festival",
                    example = "2"
            )
            @RequestParam(required = false)
            Long idFestival,

            @Parameter(
                    description = "ID de la unidad de venta",
                    example = "6"
            )
            @RequestParam(required = false)
            Long idUnidad,

            @Parameter(
                    description = "Fecha inicial (AAAA-MM-DD)",
                    example = "2026-11-01"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @Parameter(
                    description = "Fecha final (AAAA-MM-DD)",
                    example = "2026-11-30"
            )
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta) {

        // Consultar pedidos mediante la capa de servicio
        List<Pedido> pedidos = pedidoService.consultarPedidos(
                idPedido,
                idFestival,
                idUnidad,
                desde,
                hasta
        );

        // Cuando se busca un ID específico sin coincidencias,
        // devolver un error 404 con el formato JSON del grupo.
        if (idPedido != null && pedidos.isEmpty()) {

            Map<String, Object> error = new LinkedHashMap<>();

            error.put("timestamp", LocalDateTime.now());
            error.put("status", HttpStatus.NOT_FOUND.value());
            error.put("error", HttpStatus.NOT_FOUND.getReasonPhrase());
            error.put(
                    "mensaje",
                    "No se encontraron pedidos que coincidan "
                            + "con el ID y los filtros indicados."
            );

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(error);
        }

        // Convertir las entidades a DTO
        List<PedidoRespuesta> respuesta = pedidos.stream()
                .map(this::convertirRespuesta)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // ==========================================
    // GET - CONSULTAR PEDIDOS POR PLATO
    // ==========================================

    @Operation(
            summary = "Consultar pedidos por plato",
            description = "Obtiene los pedidos que contienen un plato "
                    + "determinado. Permite filtrar adicionalmente "
                    + "por festival y unidad de venta."
    )
    @ApiResponses(value = {

            @ApiResponse(
                    responseCode = "200",
                    description = "Consulta realizada correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = PedidoRespuesta.class
                                    )
                            ),
                            examples = @ExampleObject(
                                    name = "Pedidos que contienen un plato",
                                    value = """
                                            [
                                              {
                                                "idPedido": 204,
                                                "fechaPedido": "2026-11-24",
                                                "idFestival": 2,
                                                "idUnidad": 6,
                                                "detalles": [
                                                  {
                                                    "idPlato": 11,
                                                    "nombrePlato": "Pizza muzzarella",
                                                    "cantidad": 20,
                                                    "precioUnitario": 11000,
                                                    "subtotal": 220000
                                                  }
                                                ],
                                                "total": 220000
                                              }
                                            ]
                                            """
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Identificadores de búsqueda inválidos",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-15T17:30:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "Debe indicar un ID de plato válido."
                                            }
                                            """
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "No se encontraron pedidos para el plato y los filtros indicados",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content
            )
    })
    @GetMapping(
            value = "/por-plato",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Transactional(readOnly = true)
    public ResponseEntity<?> consultarPorPlato(

            @Parameter(
                    description = "ID del plato que debe contener el pedido",
                    example = "11",
                    required = true
            )
            @RequestParam(name = "idPlato")
            Long idPlato,

            @Parameter(
                    description = "ID del festival (opcional)",
                    example = "2"
            )
            @RequestParam(name = "idFestival", required = false)
            Long idFestival,

            @Parameter(
                    description = "ID de la unidad de venta (opcional)",
                    example = "6"
            )
            @RequestParam(name = "idUnidad", required = false)
            Long idUnidad) {

        // Obtener pedidos mediante la capa de servicio
        List<Pedido> pedidos = pedidoService.consultarPedidosPorPlato(
                idPlato,
                idFestival,
                idUnidad
        );

        // Si no encontramos pedidos, devolver 404
        if (pedidos.isEmpty()) {

            Map<String, Object> error = new LinkedHashMap<>();

            error.put("timestamp", LocalDateTime.now());
            error.put("status", HttpStatus.NOT_FOUND.value());
            error.put("error", HttpStatus.NOT_FOUND.getReasonPhrase());
            error.put(
                    "mensaje",
                    "No se encontraron pedidos que contengan el plato "
                            + idPlato + " con los filtros indicados."
            );

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(error);
        }

        // Convertir los pedidos encontrados a DTO
        List<PedidoRespuesta> respuesta = pedidos.stream()
                .map(this::convertirRespuesta)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // ==========================================
    // CONVERTIR PEDIDO A DTO
    // ==========================================

    private PedidoRespuesta convertirRespuesta(Pedido pedido) {

        List<DetalleRespuesta> detalles = pedido
                .getDetalles()
                .stream()
                .map(this::convertirDetalle)
                .toList();

        return new PedidoRespuesta(
                pedido.getIdPedido(),
                pedido.getFechaPedido(),
                pedido.getFestival().getIdFestival(),
                pedido.getUnidadVenta().getIdUnidad(),
                detalles,
                pedido.getTotal()
        );
    }

    // ==========================================
    // CONVERTIR DETALLE A DTO
    // ==========================================

    private DetalleRespuesta convertirDetalle(
            DetallePedido detalle) {

        return new DetalleRespuesta(
                detalle.getPlato().getIdPlato(),
                detalle.getPlato().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getCantidad()
                        * detalle.getPrecioUnitario()
        );
    }

    // ==========================================
    // VALIDAR ROL DEL USUARIO
    // ==========================================


    private void validarRolEmpleado(String username) {

        Usuario usuario = usuarioRepository
                .findByNombreConRol(username)
                .orElseThrow(() -> new UsuarioInexistenteException(
                        "El usuario indicado no existe."
                ));

        // Solo los usuarios con rol EMPLEADO
        // pueden registrar pedidos.
        if (usuario.getRol() == null ||
                !"EMPLEADO".equalsIgnoreCase(
                        usuario.getRol().getNombre())) {

            throw new UsuarioSinRolEmpleadoException(
                    "El usuario no tiene permisos para registrar pedidos. "
                            + "Esta operación es exclusiva de empleados."
            );
        }
    }

    // ==========================================
    // MANEJAR ERROR POR ROL NO PERMITIDO
    // ==========================================

    @ExceptionHandler(UsuarioSinRolEmpleadoException.class)
    public ResponseEntity<Map<String, Object>> manejarRolNoPermitido(
            UsuarioSinRolEmpleadoException ex) {

        Map<String, Object> error = new LinkedHashMap<>();

        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.FORBIDDEN.value());
        error.put("error", HttpStatus.FORBIDDEN.getReasonPhrase());
        error.put("mensaje", ex.getMessage());
        error.put("path", "/api/v1/pedidos");

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(error);
    }

    // ==========================================
    // EXCEPCIÓN ESPECÍFICA PARA ROLES
    // ==========================================

    public static class UsuarioSinRolEmpleadoException
            extends RuntimeException {

        public UsuarioSinRolEmpleadoException(String mensaje) {
            super(mensaje);
        }
    }


// ==========================================
// MANEJAR ERROR DE USUARIO INEXISTENTE
// ==========================================

    @ExceptionHandler(UsuarioInexistenteException.class)
    public ResponseEntity<Map<String, Object>> manejarUsuarioInexistente(
            UsuarioInexistenteException ex) {

        Map<String, Object> error = new LinkedHashMap<>();

        error.put("timestamp", LocalDateTime.now());
        error.put("status", HttpStatus.BAD_REQUEST.value());
        error.put("error", HttpStatus.BAD_REQUEST.getReasonPhrase());
        error.put("mensaje", ex.getMessage());
        error.put("path", "/api/v1/pedidos");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }

// ==========================================
// EXCEPCION PARA USUARIO INEXISTENTE
// ==========================================

    public static class UsuarioInexistenteException
            extends RuntimeException {

        public UsuarioInexistenteException(String mensaje) {
            super(mensaje);
        }
    }

}
