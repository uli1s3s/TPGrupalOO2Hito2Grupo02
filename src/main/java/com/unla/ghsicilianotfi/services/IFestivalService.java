package com.unla.ghsicilianotfi.services;

import com.unla.ghsicilianotfi.dtos.FestivalFormDTO;
import com.unla.ghsicilianotfi.dtos.ReporteFacturacionFestivalDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IFestivalService {

    List<FestivalFormDTO> listar();

    List<ReporteFacturacionFestivalDTO> listarFacturacion();

    List<FestivalFormDTO> listarActivos();

    List<FestivalFormDTO> filtrar(boolean onlyActive, LocalDate fechaDesde, LocalDate fechaHasta);

    Optional<FestivalFormDTO> buscarPorId(Long id);

    FestivalFormDTO guardar(FestivalFormDTO datos);

    boolean desactivar(Long id);

    boolean activar(Long id);

    boolean eliminar(Long id);

    ResultadoEliminacionFestival eliminarConResultado(Long id);
}
