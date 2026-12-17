package com.unla.ghsicilianotfi.dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Datos editables de una unidad de venta (API REST - PUT).
// El tipo, el codigo unico, el responsable y los festivales no se modifican por aca.
@Getter
@Setter
@NoArgsConstructor
public class ModificacionUnidadVentaDTO {

    // ===== Datos comunes =====

    @NotBlank(message = "El nombre comercial es obligatorio")
    private String nombreComercial;

    @NotNull(message = "La superficie es obligatoria")
    @DecimalMin(value = "0.01", message = "La superficie debe ser mayor a cero")
    private Float superficieM2;

    // ===== Solo FoodTruck =====

    private String patente;

    private Boolean electricidad;

    // ===== Solo PuestoDesmontable =====

    @Min(value = 1, message = "La cantidad de carpas debe ser al menos 1")
    private Integer cantidadCarpas;

    @Min(value = 1, message = "El tiempo de montaje debe ser al menos 1 minuto")
    private Integer tiempoMontajeMinutos;
}