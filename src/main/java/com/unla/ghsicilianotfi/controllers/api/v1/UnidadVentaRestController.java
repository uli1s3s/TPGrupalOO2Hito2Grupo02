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

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;

import com.unla.ghsicilianotfi.dtos.RegistroUnidadVentaDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.unla.ghsicilianotfi.dtos.ModificacionUnidadVentaDTO;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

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
    
    public record FestivalResumen(
            Long idFestival,
            String nombre
    ) {}
    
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
            Integer tiempoMontajeMinutos,
            // Festivales en los que participa la unidad
            List<FestivalResumen> festivales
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
    @Transactional(readOnly = true)
    public ResponseEntity<List<UnidadVentaRespuesta>> listarUnidades() {

        List<UnidadVentaRespuesta> respuesta = unidadVentaService.listarUnidades()
                .stream()
                .map(this::convertirRespuesta)
                .toList();

        return ResponseEntity.ok(respuesta);
    }
    
    // ==========================================
    // GET - FILTRAR UNIDADES
    // ==========================================

    @Operation(
            summary = "Filtrar unidades de venta",
            description = "Consulta unidades de venta con filtros opcionales y combinables: festival, tipo, "
                    + "superficie minima, electricidad (solo Food Trucks) y cantidad minima de carpas "
                    + "(solo Puestos Desmontables). Si no se envia ningun filtro, devuelve todas."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Consulta realizada correctamente (puede devolver una lista vacia)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = UnidadVentaRespuesta.class))
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametros invalidos (tipo inexistente, valores negativos o festival inexistente)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Tipo invalido",
                                    value = """
                                            {
                                              "timestamp": "2026-12-16T22:30:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "El tipo debe ser FOOD_TRUCK o PUESTO_DESMONTABLE"
                                            }
                                            """
                            )
                    )
            )
    })
    @GetMapping(value = "/filtrar", produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional(readOnly = true)
    public ResponseEntity<List<UnidadVentaRespuesta>> filtrarUnidades(

            @Parameter(description = "ID del festival en el que participa la unidad. Ej: 2")
            @RequestParam(name = "idFestival", required = false)
            Long idFestival,

            @Parameter(
                    description = "Tipo de unidad",
                    schema = @Schema(allowableValues = {"FOOD_TRUCK", "PUESTO_DESMONTABLE"})
            )
            @RequestParam(name = "tipo", required = false)
            String tipo,

            @Parameter(description = "Superficie minima en m2 (incluida). Ej: 15")
            @RequestParam(name = "superficieMinima", required = false)
            Float superficieMinima,

            @Parameter(description = "Solo Food Trucks: true = con electricidad, false = sin electricidad")
            @RequestParam(name = "electricidad", required = false)
            Boolean electricidad,

            @Parameter(description = "Solo Puestos Desmontables: cantidad minima de carpas (incluida). Ej: 2")
            @RequestParam(name = "cantidadCarpasMinima", required = false)
            Integer cantidadCarpasMinima) {

        List<UnidadVentaRespuesta> respuesta = unidadVentaService
                .filtrarUnidades(idFestival, tipo, superficieMinima, electricidad, cantidadCarpasMinima)
                .stream()
                .map(this::convertirRespuesta)
                .toList();

        return ResponseEntity.ok(respuesta);
    }
    
    // ==========================================
    // GET - OBTENER UNA UNIDAD POR ID
    // ==========================================

    @Operation(
            summary = "Obtener una unidad de venta por ID",
            description = "Devuelve el detalle de una unidad de venta. Util antes de modificarla con el PUT: "
                    + "se puede copiar la respuesta, pegarla en el cuerpo del PUT y editar solo lo necesario "
                    + "(los campos no editables se ignoran)."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Unidad encontrada",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UnidadVentaRespuesta.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No existe una unidad de venta con el id indicado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
            )
    })
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional(readOnly = true)
    public ResponseEntity<UnidadVentaRespuesta> obtenerUnidad(

            @Parameter(description = "ID de la unidad de venta")
            @PathVariable(name = "id")
            Long id) {

        UnidadVenta unidad = unidadVentaService.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una unidad de venta con id " + id));

        return ResponseEntity.ok(convertirRespuesta(unidad));
    }
    
    // ==========================================
    // POST - REGISTRAR UNIDAD DE VENTA
    // ==========================================

    @Operation(
            summary = "Registrar una unidad de venta",
            description = "Registra un Food Truck o un Puesto Desmontable junto con su usuario responsable "
                    + "y lo inscribe en un festival activo. El codigo unico (FT/PD + 8 digitos) lo genera el sistema. "
                    + "El responsable recibe por mail un codigo para verificar su cuenta."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Unidad registrada correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UnidadVentaRespuesta.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos invalidos o reglas de negocio incumplidas "
                            + "(festival inactivo o finalizado, email ya registrado, faltan datos del tipo elegido)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Error de validacion",
                                    value = """
                                            {
                                              "timestamp": "2026-12-17T10:00:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "Error de validación en los datos enviados",
                                              "detalles": {
                                                "nombreComercial": "El nombre comercial es obligatorio"
                                              }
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
    public ResponseEntity<UnidadVentaRespuesta> registrarUnidad(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de la unidad y de su responsable. Los campos de Food Truck "
                            + "(patente, electricidad) o de Puesto Desmontable (cantidadCarpas, "
                            + "tiempoMontajeMinutos) son obligatorios segun el tipoUnidad elegido. "
                            + "Los ejemplos traen valores para COMPLETAR: si se envian sin modificar, "
                            + "la API responde 400 y no registra nada.",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegistroUnidadVentaDTO.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Food Truck (completar)",
                                            value = """
                                                    {
                                                      "tipoUnidad": "FOOD_TRUCK",
                                                      "nombreComercial": "COMPLETAR - nombre comercial",
                                                      "superficieM2": 0,
                                                      "patente": "COMPLETAR",
                                                      "electricidad": false,
                                                      "emailResponsable": "completar@ejemplo.com",
                                                      "contrasenaResponsable": "COMPLETAR",
                                                      "idFestival": 0
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "Puesto Desmontable (completar)",
                                            value = """
                                                    {
                                                      "tipoUnidad": "PUESTO_DESMONTABLE",
                                                      "nombreComercial": "COMPLETAR - nombre comercial",
                                                      "superficieM2": 0,
                                                      "cantidadCarpas": 0,
                                                      "tiempoMontajeMinutos": 0,
                                                      "emailResponsable": "completar@ejemplo.com",
                                                      "contrasenaResponsable": "COMPLETAR",
                                                      "idFestival": 0
                                                    }
                                                    """
                                    )
                            }
                    )
            )
            @Valid @RequestBody RegistroUnidadVentaDTO datos) {

        UnidadVenta guardada = unidadVentaService.registrarUnidad(datos);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(guardada));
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

        // Festivales de la unidad, ordenados por id
        List<FestivalResumen> festivales = unidad.getFestivales()
                .stream()
                .map(f -> new FestivalResumen(f.getIdFestival(), f.getNombre()))
                .sorted(Comparator.comparing(FestivalResumen::idFestival))
                .toList();

        return new UnidadVentaRespuesta(
                unidad.getIdUnidad(),
                unidad.getCodigoUnico(),
                unidad.getNombreComercial(),
                unidad.getTipo(),
                unidad.getSuperficieM2(),
                patente,
                electricidad,
                cantidadCarpas,
                tiempoMontajeMinutos,
                festivales
        );
    }
    
    // ==========================================
    // PUT - MODIFICAR UNIDAD DE VENTA
    // ==========================================

    @Operation(
            summary = "Modificar una unidad de venta",
            description = "Reemplaza los datos editables de una unidad: nombre comercial, superficie y los datos "
                    + "propios de su tipo (patente y electricidad para Food Trucks; carpas y tiempo de montaje para "
                    + "Puestos Desmontables). El tipo, el codigo unico, el responsable y los festivales no se modifican. "
                    + "Los datos del otro tipo se ignoran."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Unidad modificada correctamente",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UnidadVentaRespuesta.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos invalidos o faltan los datos propios del tipo de la unidad",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No existe una unidad de venta con el id indicado",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Unidad inexistente",
                                    value = """
                                            {
                                              "timestamp": "2026-12-17T10:00:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "mensaje": "No existe una unidad de venta con id 999"
                                            }
                                            """
                            )
                    )
            )
    })
    @PutMapping(
            value = "/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    
    
    
    @Transactional
    public ResponseEntity<UnidadVentaRespuesta> modificarUnidad(

            @Parameter(description = "ID de la unidad de venta a modificar")
            @PathVariable(name = "id")
            Long id,

            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos editables de la unidad. Completar los del tipo que corresponda. "
                            + "Los ejemplos traen valores para COMPLETAR: si se envian sin modificar, "
                            + "la API responde 400 y no modifica nada.",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ModificacionUnidadVentaDTO.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Food Truck (completar)",
                                            value = """
                                                    {
                                                      "nombreComercial": "COMPLETAR - nombre comercial",
                                                      "superficieM2": 0,
                                                      "patente": "COMPLETAR",
                                                      "electricidad": false
                                                    }
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "Puesto Desmontable (completar)",
                                            value = """
                                                    {
                                                      "nombreComercial": "COMPLETAR - nombre comercial",
                                                      "superficieM2": 0,
                                                      "cantidadCarpas": 0,
                                                      "tiempoMontajeMinutos": 0
                                                    }
                                                    """
                                    )
                            }
                    )
            )
            @Valid @RequestBody ModificacionUnidadVentaDTO datos) {

        UnidadVenta modificada = unidadVentaService.modificarUnidad(id, datos)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una unidad de venta con id " + id));

        return ResponseEntity.ok(convertirRespuesta(modificada));
    }
    
    // ==========================================
    // PATCH - INSCRIBIR UNIDAD EN UN FESTIVAL
    // ==========================================

    @Operation(
            summary = "Inscribir una unidad de venta en un festival",
            description = "Agrega un festival a la lista de festivales de una unidad existente, sin modificar "
                    + "ningun otro dato. El festival debe existir, estar activo y no haber finalizado, "
                    + "y la unidad no puede estar ya inscripta en el."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Unidad inscripta correctamente (la respuesta incluye la lista de festivales actualizada)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UnidadVentaRespuesta.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Festival inexistente, inactivo o finalizado, o la unidad ya participa de ese festival",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Ya inscripta",
                                    value = """
                                            {
                                              "timestamp": "2026-12-17T10:00:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "La unidad ya participa del festival Festival de Primavera 2026"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No existe una unidad de venta con el id indicado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
            )
    })
    @PatchMapping(value = "/{id}/festivales/{idFestival}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<UnidadVentaRespuesta> inscribirEnFestival(

            @Parameter(description = "ID de la unidad de venta")
            @PathVariable(name = "id")
            Long id,

            @Parameter(description = "ID del festival en el que se inscribe la unidad")
            @PathVariable(name = "idFestival")
            Long idFestival) {

        UnidadVenta unidad = unidadVentaService.inscribirEnFestival(id, idFestival)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una unidad de venta con id " + id));

        return ResponseEntity.ok(convertirRespuesta(unidad));
    }
    // ==========================================
    // DELETE - DESINSCRIBIR UNIDAD DE UN FESTIVAL
    // ==========================================

    @Operation(
            summary = "Desinscribir una unidad de venta de un festival",
            description = "Quita un festival de la lista de festivales de una unidad (borra la relacion, no la unidad "
                    + "ni el festival). No se permite si el festival ya finalizo, si la unidad tiene pedidos o "
                    + "liquidaciones en ese festival, o si es el unico festival de la unidad."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Unidad desinscripta correctamente (la respuesta incluye la lista de festivales actualizada)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UnidadVentaRespuesta.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Festival inexistente o finalizado, la unidad no participa de el, tiene pedidos "
                            + "o liquidaciones en el, o es su unico festival",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Unico festival",
                                    value = """
                                            {
                                              "timestamp": "2026-12-17T10:00:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "mensaje": "La unidad debe participar en al menos un festival. Para dejar de participar en todos, eliminala."
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No existe una unidad de venta con el id indicado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
            )
    })
    @DeleteMapping(value = "/{id}/festivales/{idFestival}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<UnidadVentaRespuesta> desinscribirDeFestival(

            @Parameter(description = "ID de la unidad de venta")
            @PathVariable(name = "id")
            Long id,

            @Parameter(description = "ID del festival del que se desinscribe la unidad")
            @PathVariable(name = "idFestival")
            Long idFestival) {

        UnidadVenta unidad = unidadVentaService.desinscribirDeFestival(id, idFestival)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una unidad de venta con id " + id));

        return ResponseEntity.ok(convertirRespuesta(unidad));
    }
    
    // ==========================================
    // DELETE - ELIMINAR UNIDAD DE VENTA
    // ==========================================

    @Operation(
            summary = "Eliminar una unidad de venta",
            description = "Elimina fisicamente una unidad de venta. Sus inscripciones a festivales se borran y sus "
                    + "empleados quedan disponibles. Si la unidad tiene pedidos, platos, cierres de caja o "
                    + "liquidaciones registradas, no se puede eliminar. La cuenta del responsable no se elimina."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Unidad eliminada correctamente (sin contenido)"),
            @ApiResponse(
                    responseCode = "404",
                    description = "No existe una unidad de venta con el id indicado",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "La unidad tiene pedidos, platos, cierres de caja o liquidaciones registradas",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Con referencias",
                                    value = """
                                            {
                                              "timestamp": "2026-12-17T10:00:00",
                                              "status": 409,
                                              "error": "Conflict",
                                              "mensaje": "No se puede completar la operación por referencias activas en la base de datos"
                                            }
                                            """
                            )
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUnidad(

            @Parameter(description = "ID de la unidad de venta a eliminar")
            @PathVariable(name = "id")
            Long id) {

        if (!unidadVentaService.eliminarUnidad(id)) {
            throw new RecursoNoEncontradoException("No existe una unidad de venta con id " + id);
        }

        return ResponseEntity.noContent().build();
    }
    
 }
    
    
    