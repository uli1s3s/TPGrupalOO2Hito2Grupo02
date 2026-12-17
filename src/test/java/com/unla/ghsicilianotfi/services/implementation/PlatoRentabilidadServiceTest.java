package com.unla.ghsicilianotfi.services.implementation;

import com.unla.ghsicilianotfi.repositories.IPlatoRepository;
import com.unla.ghsicilianotfi.repositories.PlatoRentabilidadProjection;
import com.unla.ghsicilianotfi.services.IUnidadVentaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatoRentabilidadServiceTest {

    private IPlatoRepository platoRepository;
    private PlatoService platoService;

    @BeforeEach
    void setUp() {
        platoRepository = mock(IPlatoRepository.class);
        IUnidadVentaService unidadVentaService = mock(IUnidadVentaService.class);
        platoService = new PlatoService(platoRepository, unidadVentaService);
    }

    @Test
    void consultarRentabilidadMapeaImportesHistoricosYActuales() {
        PlatoRentabilidadProjection fila = mock(PlatoRentabilidadProjection.class);
        when(fila.getIdPlato()).thenReturn(11L);
        when(fila.getNombre()).thenReturn("Pizza muzzarella");
        when(fila.getNombreUnidad()).thenReturn("Food Truck Central");
        when(fila.getPrecioVenta()).thenReturn(12000.0);
        when(fila.getCostoProduccion()).thenReturn(6500.0);
        when(fila.getCantidadVendida()).thenReturn(10L);
        when(fila.getFacturacionTotal()).thenReturn(120000.0);
        when(fila.getCostoTotal()).thenReturn(65000.0);
        when(fila.getActivo()).thenReturn(true);
        when(platoRepository.buscarRentabilidadApi(null, null, 6L))
                .thenReturn(List.of(fila));

        var resultado = platoService.consultarRentabilidadApi(null, null, 6L);

        assertEquals(1, resultado.size());
        assertEquals(
                0,
                resultado.get(0).getRentabilidadUnitaria()
                        .compareTo(BigDecimal.valueOf(5500)));
        assertEquals(
                0,
                resultado.get(0).getRentabilidadTotal()
                        .compareTo(BigDecimal.valueOf(55000)));
        verify(platoRepository).buscarRentabilidadApi(null, null, 6L);
    }

    @Test
    void consultarRentabilidadRechazaRangoDeFechasInvertido() {
        LocalDate desde = LocalDate.of(2026, 11, 30);
        LocalDate hasta = LocalDate.of(2026, 11, 1);

        assertThrows(
                IllegalArgumentException.class,
                () -> platoService.consultarRentabilidadApi(desde, hasta, null));

        verify(platoRepository, never()).buscarRentabilidadApi(desde, hasta, null);
    }

    @Test
    void consultarRentabilidadRechazaUnidadNoPositiva() {
        assertThrows(
                IllegalArgumentException.class,
                () -> platoService.consultarRentabilidadApi(null, null, 0L));

        verify(platoRepository, never()).buscarRentabilidadApi(null, null, 0L);
    }
}
