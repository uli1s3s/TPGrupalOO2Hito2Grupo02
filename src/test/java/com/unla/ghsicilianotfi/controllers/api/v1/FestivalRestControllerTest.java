package com.unla.ghsicilianotfi.controllers.api.v1;

import com.unla.ghsicilianotfi.dtos.CostoFestivalFormDTO;
import com.unla.ghsicilianotfi.dtos.FestivalFormDTO;
import com.unla.ghsicilianotfi.entities.TipoCostoFestival;
import com.unla.ghsicilianotfi.entities.TipoUnidadAplicable;
import com.unla.ghsicilianotfi.services.IFestivalService;
import com.unla.ghsicilianotfi.services.ResultadoEliminacionFestival;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FestivalRestControllerTest {

    private IFestivalService festivalService;
    private FestivalRestController controller;

    @BeforeEach
    void setUp() {
        festivalService = mock(IFestivalService.class);
        controller = new FestivalRestController(festivalService);
    }

    @Test
    void crearFestivalIgnoraIdAutogeneradoYDevuelveCreated() {
        FestivalFormDTO request = new FestivalFormDTO();
        request.setIdFestival(99L);
        request.setNombre("Festival de prueba");
        request.setTemporada("2026");
        request.setIdUnidades(List.of());

        CostoFestivalFormDTO costo = new CostoFestivalFormDTO();
        costo.setTipoCosto(TipoCostoFestival.POR_SUPERFICIE);
        costo.setTipoUnidadAplicable(TipoUnidadAplicable.TODAS);
        costo.setMonto(new BigDecimal("1500.00"));
        costo.setAplicar(true);
        request.setCostos(List.of(costo));

        when(festivalService.guardar(any(FestivalFormDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<FestivalFormDTO> response = controller.crearFestival(request);

        ArgumentCaptor<FestivalFormDTO> datosCaptor = ArgumentCaptor.forClass(FestivalFormDTO.class);
        verify(festivalService).guardar(datosCaptor.capture());
        FestivalFormDTO datosEnviados = datosCaptor.getValue();

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNull(datosEnviados.getIdFestival());
        assertEquals(List.of(), datosEnviados.getIdUnidades());
        assertTrue(datosEnviados.getCostos().get(0).isAplicar());
        assertEquals(TipoCostoFestival.POR_SUPERFICIE, datosEnviados.getCostos().get(0).getTipoCosto());
    }

    @Test
    void listarFestivalesAplicaTresFiltrosCombinables() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        when(festivalService.filtrar(true, desde, hasta)).thenReturn(List.of());

        ResponseEntity<List<FestivalFormDTO>> response =
                controller.getFestivales(true, desde, hasta);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(), response.getBody());
        verify(festivalService).filtrar(true, desde, hasta);
    }

    @Test
    void desactivarFestivalDevuelveOkCuandoElServicioLoDesactiva() {
        when(festivalService.desactivar(7L)).thenReturn(true);

        ResponseEntity<String> response = controller.desactivarFestival(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Festival desactivado correctamente", response.getBody());
    }

    @Test
    void desactivarFestivalDevuelveNotFoundCuandoNoExiste() {
        when(festivalService.desactivar(7L)).thenReturn(false);

        ResponseEntity<String> response = controller.desactivarFestival(7L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void activarFestivalDevuelveMensajeCuandoSeActiva() {
        when(festivalService.activar(7L)).thenReturn(true);

        ResponseEntity<String> response = controller.activarFestival(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Festival activado correctamente", response.getBody());
    }

    @Test
    void activarFestivalDevuelveNotFoundCuandoNoExiste() {
        when(festivalService.activar(7L)).thenReturn(false);

        ResponseEntity<String> response = controller.activarFestival(7L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void eliminarFestivalDevuelveMensajeCuandoSeElimina() {
        when(festivalService.eliminarConResultado(7L))
                .thenReturn(ResultadoEliminacionFestival.ELIMINADO);

        ResponseEntity<?> response = controller.eliminarFestival(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Festival eliminado correctamente", response.getBody());
    }

    @Test
    void eliminarFestivalDevuelveNotFoundCuandoNoExiste() {
        when(festivalService.eliminarConResultado(7L))
                .thenReturn(ResultadoEliminacionFestival.NO_ENCONTRADO);

        ResponseEntity<?> response = controller.eliminarFestival(7L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void eliminarFestivalDevuelveConflictCuandoTienePedidos() {
        when(festivalService.eliminarConResultado(7L))
                .thenReturn(ResultadoEliminacionFestival.CON_PEDIDOS);

        ResponseEntity<?> response = controller.eliminarFestival(7L);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(
                "No se puede eliminar un festival que tiene pedidos asociados",
                response.getBody());
    }
}
