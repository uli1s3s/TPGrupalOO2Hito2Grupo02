package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.CategoriaCocineroDTO;
import com.unla.ghsicilianotfi.services.ICategoriaCocineroService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias-cocinero")
@Tag(name = "Categorías de Cocinero", description = "Endpoints para consultar y administrar las categorías gastronómicas de los cocineros")
public class CategoriaCocineroRestController {

    private final ICategoriaCocineroService categoriaCocineroService;

    public CategoriaCocineroRestController(ICategoriaCocineroService categoriaCocineroService) {
        this.categoriaCocineroService = categoriaCocineroService;
    }

    @Operation(
            summary = "Listar todas las categorías de cocinero",
            description = "Obtiene el listado completo de categorías gastronómicas disponibles (necesario para conocer los IDs válidos al dar de alta un cocinero)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Listado de categorías obtenido exitosamente",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = CategoriaCocineroDTO.class))))
    })
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CategoriaCocineroDTO>> getCategorias() {
        return ResponseEntity.ok(categoriaCocineroService.getAll());
    }

    @Operation(
            summary = "Obtener una categoría por su ID",
            description = "Retorna el detalle de una categoría de cocinero según su identificador único."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Categoría encontrada",
                    content = @Content(schema = @Schema(implementation = CategoriaCocineroDTO.class))),
            @ApiResponse(responseCode = "404", description = "Categoría no encontrada con el ID indicado")
    })
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CategoriaCocineroDTO> getCategoriaById(
            @Parameter(description = "Identificador único de la categoría", example = "1")
            @PathVariable(name = "id") Long id) {
        return categoriaCocineroService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(
            summary = "Crear una nueva categoría de cocinero",
            description = "Registra una nueva categoría gastronómica validando que su nombre no esté duplicado."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Categoría creada exitosamente",
                    content = @Content(schema = @Schema(implementation = CategoriaCocineroDTO.class))),
            @ApiResponse(responseCode = "400", description = "Nombre vacío o categoría duplicada")
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createCategoria(@Valid @RequestBody CategoriaCocineroDTO dto) {
        dto.setIdCategoria(null);
        try {
            CategoriaCocineroDTO creada = categoriaCocineroService.insertOrUpdate(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(creada);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @Operation(
            summary = "Actualizar una categoría de cocinero",
            description = "Modifica el nombre de una categoría existente validando que no coincida con otra categoría ya registrada."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Categoría actualizada exitosamente",
                    content = @Content(schema = @Schema(implementation = CategoriaCocineroDTO.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o nombre duplicado"),
            @ApiResponse(responseCode = "404", description = "Categoría no encontrada con el ID indicado")
    })
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> updateCategoria(
            @Parameter(description = "Identificador único de la categoría a modificar", example = "1")
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody CategoriaCocineroDTO dto) {
        if (categoriaCocineroService.findById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        dto.setIdCategoria(id);
        try {
            CategoriaCocineroDTO actualizada = categoriaCocineroService.insertOrUpdate(dto);
            return ResponseEntity.ok(actualizada);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @Operation(
            summary = "Eliminar una categoría de cocinero",
            description = "Elimina una categoría siempre que no esté asignada a ningún cocinero."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Categoría eliminada con éxito"),
            @ApiResponse(responseCode = "400", description = "No se puede eliminar la categoría porque tiene cocineros asociados"),
            @ApiResponse(responseCode = "404", description = "Categoría no encontrada")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCategoria(
            @Parameter(description = "Identificador único de la categoría a eliminar", example = "1")
            @PathVariable(name = "id") Long id) {
        try {
            if (categoriaCocineroService.remove(id)) {
                return ResponseEntity.ok("Categoría eliminada con éxito");
            }
            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}