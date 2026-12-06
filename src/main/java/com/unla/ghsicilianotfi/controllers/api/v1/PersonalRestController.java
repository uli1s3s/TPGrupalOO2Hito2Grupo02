package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.AltaEmpleadoDTO;
import com.unla.ghsicilianotfi.services.IEmpleadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/personal")
@Tag(name = "Personal", description = "Endpoints de consulta unificada de todo el personal del predio (Cocineros y Cajeros)")
public class PersonalRestController {

    private final IEmpleadoService empleadoService;

    public PersonalRestController(IEmpleadoService empleadoService) {
        this.empleadoService = empleadoService;
    }

    @Operation(
            summary = "Listar todo el personal",
            description = "Obtiene el listado unificado de cocineros y cajeros, con opción de incluir únicamente al personal activo."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Listado de personal obtenido exitosamente",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = AltaEmpleadoDTO.class))))
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<AltaEmpleadoDTO>> getPersonal(
            @Parameter(description = "Si es true, devuelve solo empleados activos", example = "false")
            @RequestParam(name = "soloActivos", required = false, defaultValue = "false") boolean soloActivos) {
        List<AltaEmpleadoDTO> lista = soloActivos
                ? empleadoService.traerTodosActivos()
                : empleadoService.traerTodos();
        return ResponseEntity.ok(lista);
    }

    @Operation(
            summary = "Filtrar personal con criterios múltiples",
            description = "Permite buscar y filtrar de forma combinada entre cocineros y cajeros por texto (nombre, apellido o DNI), tipo de empleado, estado, sueldo mínimo, categoría de cocinero o turno de cajero. Todos los parámetros son opcionales."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Listado de personal que coincide con los filtros",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = AltaEmpleadoDTO.class))))
    })
    @GetMapping(value = "/filtrar", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<AltaEmpleadoDTO>> filtrarPersonal(
            @Parameter(description = "Texto a buscar en nombre, apellido o DNI", example = "Gomez")
            @RequestParam(name = "busqueda", required = false) String busqueda,

            @Parameter(description = "Tipo de empleado: COCINERO, CAJERO o TODOS", example = "COCINERO")
            @RequestParam(name = "tipo", required = false) String tipo,

            @Parameter(description = "Estado laboral (true: activos, false: inactivos)", example = "true")
            @RequestParam(name = "activo", required = false) Boolean activo,

            @Parameter(description = "Sueldo base mínimo mensual", example = "200000.0")
            @RequestParam(name = "sueldoMinimo", required = false) Double sueldoMinimo,

            @Parameter(description = "ID de categoría (filtra cocineros de esa categoría)", example = "1")
            @RequestParam(name = "idCategoria", required = false) Long idCategoria,

            @Parameter(description = "Turno laboral (filtra cajeros de ese turno: MAÑANA, TARDE o NOCHE)", example = "MAÑANA")
            @RequestParam(name = "turno", required = false) String turno) {
        return ResponseEntity.ok(
                empleadoService.filtrarPersonal(busqueda, tipo, activo, sueldoMinimo, idCategoria, turno)
        );
    }

    @Operation(
            summary = "Obtener un empleado por su ID",
            description = "Busca y retorna los datos de un cocinero o cajero según su identificador único de personal."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Empleado encontrado",
                    content = @Content(schema = @Schema(implementation = AltaEmpleadoDTO.class))),
            @ApiResponse(responseCode = "404", description = "No se encontró ningún empleado con el ID indicado")
    })
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AltaEmpleadoDTO> getPersonalById(
            @Parameter(description = "Identificador único del personal", example = "1")
            @PathVariable(name = "id") Long id) {
        return empleadoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}