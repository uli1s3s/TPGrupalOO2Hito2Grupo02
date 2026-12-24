package com.unla.ghsicilianotfi.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RankingPlatoDTO {

    private int posicion;
    private Long idPlato;
    private String nombre;
    private String nombreUnidad;
    private Long cantidadVendida;
    private Double facturacion;
}
