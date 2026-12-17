package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.ReporteRentabilidadPlatoDTO;
import com.unla.ghsicilianotfi.services.implementation.PlatoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatoRentabilidadRestControllerTest {

    private PlatoService platoService;
    private PlatoRestController controller;

    @BeforeEach
    void setUp() {
        platoService = mock(PlatoService.class);
        controller = new PlatoRestController(platoService);
    }

    @Test
    void consultarRentabilidadDevuelveReporteYAplicaFiltros() {
        LocalDate desde = LocalDate.of(2026, 11, 1);
        LocalDate hasta = LocalDate.of(2026, 11, 30);
        ReporteRentabilidadPlatoDTO plato = new ReporteRentabilidadPlatoDTO(
                11L,
                "Pizza muzzarella",
                "Food Truck Central",
                BigDecimal.valueOf(12000),
                BigDecimal.valueOf(6500),
                BigDecimal.valueOf(5500),
                BigDecimal.valueOf(45.83),
                10L,
                BigDecimal.valueOf(120000),
                BigDecimal.valueOf(55000),
                true);
        when(platoService.consultarRentabilidadApi(desde, hasta, 6L))
                .thenReturn(List.of(plato));

        ResponseEntity<List<ReporteRentabilidadPlatoDTO>> response =
                controller.consultarRentabilidad(desde, hasta, 6L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(plato), response.getBody());
        verify(platoService).consultarRentabilidadApi(desde, hasta, 6L);
    }
}
