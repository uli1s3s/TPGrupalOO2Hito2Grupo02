package com.unla.ghsicilianotfi.services.implementation;

import com.unla.ghsicilianotfi.dtos.CostoFestivalFormDTO;
import com.unla.ghsicilianotfi.dtos.FestivalFormDTO;
import com.unla.ghsicilianotfi.repositories.FestivalFacturacionProjection;
import com.unla.ghsicilianotfi.entities.Costo;
import com.unla.ghsicilianotfi.entities.Festival;
import com.unla.ghsicilianotfi.entities.Pedido;
import com.unla.ghsicilianotfi.entities.TipoCostoFestival;
import com.unla.ghsicilianotfi.entities.TipoUnidadAplicable;
import com.unla.ghsicilianotfi.repositories.IFestivalRepository;
import com.unla.ghsicilianotfi.repositories.IUnidadVentaRepository;
import com.unla.ghsicilianotfi.services.ResultadoEliminacionFestival;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FestivalServiceTest {

    private IFestivalRepository festivalRepository;
    private com.unla.ghsicilianotfi.repositories.IUnidadVentaRepository unidadVentaRepository;
    private FestivalService festivalService;

    @BeforeEach
    void setUp() {
        festivalRepository = org.mockito.Mockito.mock(IFestivalRepository.class);
        unidadVentaRepository = org.mockito.Mockito.mock(com.unla.ghsicilianotfi.repositories.IUnidadVentaRepository.class);
        festivalService = new FestivalService(festivalRepository, unidadVentaRepository);
    }

    @Test
    void guardarRechazaFechasInvertidas() {
        FestivalFormDTO datos = festivalValido();
        datos.setFechaInicio(LocalDate.of(2026, 11, 10));
        datos.setFechaFin(LocalDate.of(2026, 11, 9));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> festivalService.guardar(datos));

        assertEquals("La fecha de fin no puede ser anterior a la fecha de inicio", error.getMessage());
        verifyNoInteractions(festivalRepository);
    }

    @Test
    void guardarPermiteNoConfigurarCostosOpcionales() {
        FestivalFormDTO datos = festivalValido();
        when(festivalRepository.save(any(Festival.class))).thenAnswer(invocation -> {
            Festival guardado = invocation.getArgument(0);
            guardado.setIdFestival(1L);
            return guardado;
        });

        FestivalFormDTO resultado = festivalService.guardar(datos);

        assertEquals(1L, resultado.getIdFestival());
        assertEquals(0, resultado.getCostos().size());
        verify(festivalRepository).save(any(Festival.class));
    }

    @Test
    void guardarPersisteSoloCostosHabilitados() {
        FestivalFormDTO datos = festivalValido();
        CostoFestivalFormDTO costoActivo = datos.getCostos().get(0);
        costoActivo.setAplicar(true);
        costoActivo.setMonto(new BigDecimal("1250.50"));

        when(festivalRepository.save(any(Festival.class))).thenAnswer(invocation -> {
            Festival guardado = invocation.getArgument(0);
            guardado.setIdFestival(1L);
            return guardado;
        });

        FestivalFormDTO resultado = festivalService.guardar(datos);

        assertEquals(1L, resultado.getIdFestival());
        assertEquals(1, resultado.getCostos().size());
        assertEquals(TipoCostoFestival.POR_SUPERFICIE, resultado.getCostos().get(0).getTipoCosto());
        assertEquals(new BigDecimal("1250.50"), resultado.getCostos().get(0).getMonto());
        verify(festivalRepository).save(any(Festival.class));
    }

    @Test
    void guardarRechazaCostoHabilitadoSinMonto() {
        FestivalFormDTO datos = festivalValido();
        datos.getCostos().get(0).setAplicar(true);

        assertThrows(IllegalArgumentException.class, () -> festivalService.guardar(datos));

        verifyNoInteractions(festivalRepository);
    }

    @Test
    void guardarEliminaCostosDeshabilitadosAlEditar() {
        Festival existente = new Festival();
        existente.setIdFestival(5L);
        existente.setNombre("Festival existente");
        existente.setTemporada("2026");
        existente.setFechaInicio(LocalDate.of(2026, 11, 1));
        existente.setFechaFin(LocalDate.of(2026, 11, 7));
        for (TipoCostoFestival tipo : TipoCostoFestival.configurables()) {
            Costo costo = new Costo();
            costo.setFestival(existente);
            costo.setTipoCosto(tipo);
            costo.setTipoUnidadAplicable(TipoUnidadAplicable.TODAS);
            costo.setMonto(BigDecimal.ONE);
            existente.getCostos().add(costo);
        }
        when(festivalRepository.findById(5L)).thenReturn(java.util.Optional.of(existente));
        when(festivalRepository.save(any(Festival.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FestivalFormDTO datos = festivalValido();
        datos.setIdFestival(5L);
        datos.getCostos().get(1).setAplicar(true);
        datos.getCostos().get(1).setMonto(new BigDecimal("50.00"));

        FestivalFormDTO resultado = festivalService.guardar(datos);

        assertEquals(1, resultado.getCostos().size());
        assertEquals(TipoCostoFestival.POR_MONTAJE, resultado.getCostos().get(0).getTipoCosto());
        assertEquals(1, existente.getCostos().size());
    }

    @Test
    void listarActivosDevuelveFestivalesActivosConSusDatos() {
        Festival festival = new Festival();
        festival.setIdFestival(1L);
        festival.setNombre("Festival activo");
        festival.setTemporada("2026");
        festival.setFechaInicio(LocalDate.of(2026, 11, 1));
        festival.setFechaFin(LocalDate.of(2026, 11, 7));
        festival.setActivo(true);
        festival.setCostos(List.of());
        when(festivalRepository.findByActivoTrue()).thenReturn(List.of(festival));

        List<FestivalFormDTO> resultado = festivalService.listarActivos();

        assertEquals(1, resultado.size());
        assertEquals("Festival activo", resultado.get(0).getNombre());
        assertEquals(true, resultado.get(0).isActivo());
        verify(festivalRepository).findByActivoTrue();
    }

    @Test
    void filtrarCombinaEstadoYRangoDeFechas() {
        Festival festival = new Festival();
        festival.setIdFestival(1L);
        festival.setNombre("Festival activo");
        festival.setTemporada("2026");
        festival.setFechaInicio(LocalDate.of(2026, 12, 10));
        festival.setFechaFin(LocalDate.of(2026, 12, 20));
        festival.setActivo(true);
        festival.setCostos(List.of());
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        when(festivalRepository.buscarConFiltros(true, desde, hasta))
                .thenReturn(List.of(festival));

        List<FestivalFormDTO> resultado =
                festivalService.filtrar(true, desde, hasta);

        assertEquals(1, resultado.size());
        assertEquals("Festival activo", resultado.get(0).getNombre());
        assertTrue(resultado.get(0).isActivo());
        verify(festivalRepository).buscarConFiltros(true, desde, hasta);
    }

    @Test
    void filtrarIncluyeActivosEInactivosCuandoOnlyActiveEsFalse() {
        Festival activo = new Festival();
        activo.setIdFestival(1L);
        activo.setNombre("Festival activo");
        activo.setTemporada("2026");
        activo.setFechaInicio(LocalDate.of(2026, 12, 10));
        activo.setFechaFin(LocalDate.of(2026, 12, 20));
        activo.setActivo(true);
        activo.setCostos(List.of());

        Festival inactivo = new Festival();
        inactivo.setIdFestival(2L);
        inactivo.setNombre("Festival inactivo");
        inactivo.setTemporada("2026");
        inactivo.setFechaInicio(LocalDate.of(2026, 12, 10));
        inactivo.setFechaFin(LocalDate.of(2026, 12, 20));
        inactivo.setActivo(false);
        inactivo.setCostos(List.of());

        when(festivalRepository.buscarConFiltros(false, null, null))
                .thenReturn(List.of(activo, inactivo));

        List<FestivalFormDTO> resultado = festivalService.filtrar(false, null, null);

        assertEquals(2, resultado.size());
        assertTrue(resultado.get(0).isActivo());
        assertFalse(resultado.get(1).isActivo());
        verify(festivalRepository).buscarConFiltros(false, null, null);
    }

    @Test
    void filtrarRechazaFechasInvertidas() {
        LocalDate desde = LocalDate.of(2026, 12, 31);
        LocalDate hasta = LocalDate.of(2026, 12, 1);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> festivalService.filtrar(false, desde, hasta));

        assertEquals(
                "fechaDesde no puede ser mayor que fechaHasta",
                error.getMessage());
        verifyNoInteractions(festivalRepository);
    }

    @Test
    void listarFacturacionDevuelveLasFilasDelRanking() {
        FestivalFacturacionProjection fila = org.mockito.Mockito.mock(FestivalFacturacionProjection.class);
        when(fila.getIdFestival()).thenReturn(2L);
        when(fila.getNombre()).thenReturn("Festival de prueba");
        when(fila.getFacturacion()).thenReturn(12500.50);
        when(festivalRepository.findFacturacionPorFestival()).thenReturn(List.of(fila));

        var resultado = festivalService.listarFacturacion();

        assertEquals(1, resultado.size());
        assertEquals(2L, resultado.get(0).getIdFestival());
        assertEquals("Festival de prueba", resultado.get(0).getNombre());
        assertEquals(12500.50, resultado.get(0).getFacturacion(), 0.001);
        verify(festivalRepository).findFacturacionPorFestival();
    }

    @Test
    void desactivarFestivalActivoLoMarcaInactivo() {
        Festival festival = new Festival();
        festival.setIdFestival(7L);
        festival.setActivo(true);
        when(festivalRepository.findById(7L)).thenReturn(Optional.of(festival));
        when(festivalRepository.save(festival)).thenReturn(festival);

        assertTrue(festivalService.desactivar(7L));
        assertFalse(festival.isActivo());
        verify(festivalRepository).save(festival);
    }

    @Test
    void desactivarFestivalInactivoRechazaLaOperacion() {
        Festival festival = new Festival();
        festival.setIdFestival(7L);
        festival.setActivo(false);
        when(festivalRepository.findById(7L)).thenReturn(Optional.of(festival));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> festivalService.desactivar(7L));

        assertEquals("El festival ya se encuentra inactivo", error.getMessage());
        verify(festivalRepository, never()).save(any(Festival.class));
    }

    @Test
    void desactivarFestivalInexistenteDevuelveFalse() {
        when(festivalRepository.findById(7L)).thenReturn(Optional.empty());

        assertFalse(festivalService.desactivar(7L));

        verify(festivalRepository, never()).save(any(Festival.class));
    }

    @Test
    void activarFestivalInactivoLoMarcaActivo() {
        Festival festival = new Festival();
        festival.setIdFestival(7L);
        festival.setActivo(false);
        when(festivalRepository.findById(7L)).thenReturn(Optional.of(festival));
        when(festivalRepository.save(festival)).thenReturn(festival);

        assertTrue(festivalService.activar(7L));
        assertTrue(festival.isActivo());
        verify(festivalRepository).save(festival);
    }

    @Test
    void activarFestivalActivoRechazaLaOperacion() {
        Festival festival = new Festival();
        festival.setIdFestival(7L);
        festival.setActivo(true);
        when(festivalRepository.findById(7L)).thenReturn(Optional.of(festival));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> festivalService.activar(7L));

        assertEquals("El festival ya se encuentra activo", error.getMessage());
        verify(festivalRepository, never()).save(any(Festival.class));
    }

    @Test
    void activarFestivalInexistenteDevuelveFalse() {
        when(festivalRepository.findById(7L)).thenReturn(Optional.empty());

        assertFalse(festivalService.activar(7L));

        verify(festivalRepository, never()).save(any(Festival.class));
    }

    @Test
    void eliminarConResultadoEliminaFestivalSinPedidos() {
        Festival festival = new Festival();
        festival.setIdFestival(7L);
        when(festivalRepository.findById(7L)).thenReturn(Optional.of(festival));

        ResultadoEliminacionFestival resultado = festivalService.eliminarConResultado(7L);

        assertEquals(ResultadoEliminacionFestival.ELIMINADO, resultado);
        verify(festivalRepository).deleteById(7L);
    }

    @Test
    void eliminarConResultadoNoEliminaFestivalConPedidos() {
        Festival festival = new Festival();
        festival.setIdFestival(7L);
        festival.getPedidos().add(new Pedido());
        when(festivalRepository.findById(7L)).thenReturn(Optional.of(festival));

        ResultadoEliminacionFestival resultado = festivalService.eliminarConResultado(7L);

        assertEquals(ResultadoEliminacionFestival.CON_PEDIDOS, resultado);
        verify(festivalRepository, never()).deleteById(7L);
    }

    @Test
    void eliminarConResultadoInformaFestivalInexistente() {
        when(festivalRepository.findById(7L)).thenReturn(Optional.empty());

        ResultadoEliminacionFestival resultado = festivalService.eliminarConResultado(7L);

        assertEquals(ResultadoEliminacionFestival.NO_ENCONTRADO, resultado);
        verify(festivalRepository, never()).deleteById(7L);
    }

    private FestivalFormDTO festivalValido() {
        FestivalFormDTO datos = new FestivalFormDTO();
        datos.setNombre("Festival de prueba");
        datos.setTemporada("2026");
        datos.setFechaInicio(LocalDate.of(2026, 11, 1));
        datos.setFechaFin(LocalDate.of(2026, 11, 7));
        List<CostoFestivalFormDTO> costos = TipoCostoFestival.configurables().stream()
                .map(tipo -> {
                    CostoFestivalFormDTO costo = new CostoFestivalFormDTO();
                    costo.setTipoCosto(tipo);
                    costo.setTipoUnidadAplicable(TipoUnidadAplicable.TODAS);
                    return costo;
                })
                .toList();
        datos.setCostos(new ArrayList<>(costos));
        return datos;
    }
}
