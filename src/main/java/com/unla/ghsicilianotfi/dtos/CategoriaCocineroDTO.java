package com.unla.ghsicilianotfi.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO para la gestión de categorías gastronómicas de cocineros")
public class CategoriaCocineroDTO {

    @Schema(description = "Identificador único de la categoría (autoincremental, omitir al crear)", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long idCategoria;

    @NotBlank(message = "El nombre de la categoría es obligatorio")
    @Schema(description = "Nombre único de la categoría", example = "Chef Ejecutivo")
    private String nombre;
}