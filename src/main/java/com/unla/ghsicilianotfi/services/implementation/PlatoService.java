package com.unla.ghsicilianotfi.services.implementation;

import com.unla.ghsicilianotfi.dtos.PlatoFormDTO;
import com.unla.ghsicilianotfi.dtos.ReporteRentabilidadPlatoDTO;
import com.unla.ghsicilianotfi.dtos.RankingPlatoDTO;
import com.unla.ghsicilianotfi.entities.Plato;
import com.unla.ghsicilianotfi.entities.UnidadVenta;
import com.unla.ghsicilianotfi.repositories.IPlatoRepository;
import com.unla.ghsicilianotfi.repositories.PlatoRentabilidadProjection;
import com.unla.ghsicilianotfi.repositories.PlatoRankingProjection;
import com.unla.ghsicilianotfi.services.IPlatoService;
import com.unla.ghsicilianotfi.services.IUnidadVentaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PlatoService implements IPlatoService {

    private final IPlatoRepository platoRepository;
    private final IUnidadVentaService unidadVentaService;

    @PersistenceContext
    private EntityManager entityManager;

    public PlatoService(IPlatoRepository platoRepository,
                        IUnidadVentaService unidadVentaService) {
        this.platoRepository = platoRepository;
        this.unidadVentaService = unidadVentaService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlatoFormDTO> listarPorResponsable(String nombreResponsable) {
        return platoRepository.findByUnidadVenta_Responsable_NombreOrderByNombreAsc(nombreResponsable)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReporteRentabilidadPlatoDTO> listarRentabilidadPorResponsable(
            String nombreResponsable) {
        return platoRepository.buscarRentabilidadPorResponsable(nombreResponsable)
                .stream()
                .map(this::toReporteRentabilidad)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReporteRentabilidadPlatoDTO> consultarRentabilidadApi(
            LocalDate desde,
            LocalDate hasta,
            Long idUnidad) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException(
                    "desde no puede ser mayor que hasta");
        }
        if (idUnidad != null && idUnidad <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la unidad debe ser positivo.");
        }

        return platoRepository.buscarRentabilidadApi(desde, hasta, idUnidad)
                .stream()
                .map(this::toReporteRentabilidad)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RankingPlatoDTO> consultarRankingVentasApi(
            LocalDate desde,
            LocalDate hasta,
            Long idUnidad) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException(
                    "desde no puede ser mayor que hasta");
        }
        if (idUnidad != null && idUnidad <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la unidad debe ser positivo.");
        }

        List<PlatoRankingProjection> filas =
                platoRepository.buscarRankingVentasApi(desde, hasta, idUnidad);
        List<RankingPlatoDTO> resultado = new java.util.ArrayList<>();
        for (int i = 0; i < filas.size(); i++) {
            PlatoRankingProjection fila = filas.get(i);
            resultado.add(new RankingPlatoDTO(
                    i + 1,
                    fila.getIdPlato(),
                    fila.getNombre(),
                    fila.getNombreUnidad(),
                    fila.getCantidadVendida(),
                    fila.getFacturacion()));
        }
        return resultado;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> listarIdsPlatosEstrellaPorResponsable(String nombreResponsable) {
        Set<Long> idsUnidades = unidadVentaService.listarPorResponsable(nombreResponsable)
                .stream()
                .map(UnidadVenta::getIdUnidad)
                .collect(Collectors.toSet());
        if (idsUnidades.isEmpty()) {
            return Set.of();
        }
        Map<Long, Long> platoEstrellaPorUnidad = new LinkedHashMap<>();
        platoRepository.buscarPlatosMasVendidosPorUnidad(idsUnidades).stream()
                .filter(ranking -> idsUnidades.contains(ranking.getIdUnidad()))
                .forEach(ranking -> platoEstrellaPorUnidad.putIfAbsent(
                        ranking.getIdUnidad(), ranking.getIdPlato()));
        return Set.copyOf(platoEstrellaPorUnidad.values());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlatoFormDTO> buscarPorId(Long id, String nombreResponsable) {
        return platoRepository.findById(id)
                .filter(plato -> perteneceAlResponsable(plato, nombreResponsable))
                .map(this::toDTO);
    }

    @Override
    @Transactional
    public PlatoFormDTO guardar(PlatoFormDTO datos, String nombreResponsable) {
        validar(datos);

        List<UnidadVenta> unidades = unidadVentaService.listarPorResponsable(nombreResponsable);
        UnidadVenta unidad = unidades.stream()
                .filter(item -> item.getIdUnidad().equals(datos.getIdUnidad()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "La unidad seleccionada no pertenece a tu usuario"));

        Plato plato;
        if (datos.getIdPlato() == null) {
            plato = new Plato();
        } else {
            plato = platoRepository.findById(datos.getIdPlato())
                    .filter(item -> perteneceAUnidades(item, unidades))
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No se encontró el plato en tus unidades"));
        }

        plato.setNombre(datos.getNombre().trim());
        plato.setPrecioVenta(datos.getPrecioVenta().doubleValue());
        plato.setCostoProduccion(datos.getCostoProduccion().doubleValue());
        plato.setUnidadVenta(unidad);

        return toDTO(platoRepository.save(plato));
    }

    @Override
    @Transactional
    public boolean cambiarEstado(Long id, String nombreResponsable, boolean activo) {
        Optional<Plato> resultado = platoRepository.findById(id)
                .filter(plato -> perteneceAlResponsable(plato, nombreResponsable));
        if (resultado.isEmpty()) {
            return false;
        }
        resultado.get().setActivo(activo);
        return true;
    }

    private void validar(PlatoFormDTO datos) {
        if (datos == null
                || datos.getNombre() == null
                || datos.getNombre().isBlank()
                || datos.getNombre().trim().length() > 100
                || datos.getPrecioVenta() == null
                || datos.getCostoProduccion() == null
                || datos.getIdUnidad() == null
                || !montoValido(datos.getPrecioVenta())
                || !montoValido(datos.getCostoProduccion())) {
            throw new IllegalArgumentException("Los datos del plato no son válidos");
        }
    }

    private boolean montoValido(BigDecimal monto) {
        return monto.signum() >= 0
                && monto.scale() <= 2
                && monto.precision() - monto.scale() <= 10;
    }

    private boolean perteneceAlResponsable(Plato plato, String nombreResponsable) {
        return plato.getUnidadVenta() != null
                && plato.getUnidadVenta().getResponsable() != null
                && nombreResponsable.equals(plato.getUnidadVenta().getResponsable().getNombre());
    }

    private boolean perteneceAUnidades(Plato plato, List<UnidadVenta> unidades) {
        return plato.getUnidadVenta() != null
                && unidades.stream().anyMatch(unidad ->
                        unidad.getIdUnidad().equals(plato.getUnidadVenta().getIdUnidad()));
    }

    private PlatoFormDTO toDTO(Plato plato) {
        PlatoFormDTO dto = new PlatoFormDTO();
        dto.setIdPlato(plato.getIdPlato());
        dto.setNombre(plato.getNombre());
        dto.setPrecioVenta(BigDecimal.valueOf(plato.getPrecioVenta()));
        dto.setCostoProduccion(BigDecimal.valueOf(plato.getCostoProduccion()));
        dto.setIdUnidad(plato.getUnidadVenta().getIdUnidad());
        dto.setNombreUnidad(plato.getUnidadVenta().getNombreComercial());
        dto.setActivo(plato.isActivo());
        return dto;
    }

    private ReporteRentabilidadPlatoDTO toReporteRentabilidad(
            PlatoRentabilidadProjection plato) {
        BigDecimal precioVenta = BigDecimal.valueOf(plato.getPrecioVenta());
        BigDecimal costoProduccion = BigDecimal.valueOf(plato.getCostoProduccion());
        BigDecimal rentabilidadUnitaria = precioVenta.subtract(costoProduccion);
        BigDecimal margenPorcentaje = precioVenta.signum() == 0
                ? null
                : rentabilidadUnitaria
                        .multiply(BigDecimal.valueOf(100))
                        .divide(precioVenta, 2, RoundingMode.HALF_UP);
        BigDecimal facturacionTotal = BigDecimal.valueOf(plato.getFacturacionTotal());
        BigDecimal costoTotal = BigDecimal.valueOf(plato.getCostoTotal());

        return new ReporteRentabilidadPlatoDTO(
                plato.getIdPlato(),
                plato.getNombre(),
                plato.getNombreUnidad(),
                precioVenta,
                costoProduccion,
                rentabilidadUnitaria,
                margenPorcentaje,
                plato.getCantidadVendida(),
                facturacionTotal,
                facturacionTotal.subtract(costoTotal),
                Boolean.TRUE.equals(plato.getActivo()));
    }

    // ==========================================
    // HITO 3 - CONSULTAR PLATOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<PlatoFormDTO> consultarPlatosApi(
            Long idPlato,
            String nombre,
            Long idUnidad,
            Boolean activo,
            Double precioMaximo) {

        if (idPlato != null && idPlato <= 0) {
            throw new IllegalArgumentException(
                    "El ID del plato debe ser positivo."
            );
        }

        if (idUnidad != null && idUnidad <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la unidad debe ser positivo."
            );
        }

        if (precioMaximo != null
                && (!Double.isFinite(precioMaximo)
                || precioMaximo < 0)) {
            throw new IllegalArgumentException(
                    "El precio máximo debe ser un valor válido."
            );
        }

        if (nombre != null) {
            nombre = nombre.trim();

            if (nombre.isEmpty()) {
                nombre = null;
            }
        }

        return platoRepository.buscarPlatosApi(
                idPlato,
                nombre,
                idUnidad,
                activo,
                precioMaximo
        ).stream().map(this::toDTO).toList();
    }


    // ==========================================
    // HITO 3 - POST: CREAR PLATO
    // ==========================================

    @Transactional
    public PlatoFormDTO crearPlatoApi(PlatoFormDTO datos) {

        validar(datos);

        UnidadVenta unidad = buscarUnidadApi(datos.getIdUnidad());

        Plato plato = new Plato();
        plato.setNombre(datos.getNombre().trim());
        plato.setPrecioVenta(datos.getPrecioVenta().doubleValue());
        plato.setCostoProduccion(datos.getCostoProduccion().doubleValue());
        plato.setUnidadVenta(unidad);
        plato.setActivo(true);

        return toDTO(platoRepository.save(plato));
    }

    // ==========================================
    // HITO 3 - PUT: ACTUALIZAR PLATO
    // ==========================================

    @Transactional
    public PlatoFormDTO actualizarPlatoApi(
            Long idPlato,
            PlatoFormDTO datos) {

        validarIdApi(idPlato);
        validar(datos);

        Plato plato = platoRepository.findById(idPlato)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe el plato con ID " + idPlato
                ));

        UnidadVenta unidad = buscarUnidadApi(datos.getIdUnidad());

        boolean cambioDeUnidad =
                plato.getUnidadVenta() == null
                        || !plato.getUnidadVenta().getIdUnidad()
                        .equals(unidad.getIdUnidad());

        // No trasladar a otra unidad un plato con ventas históricas.
        if (cambioDeUnidad
                && platoRepository.contarDetallesPorPlato(idPlato) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede cambiar de unidad un plato "
                            + "que tiene pedidos registrados."
            );
        }

        plato.setNombre(datos.getNombre().trim());
        plato.setPrecioVenta(datos.getPrecioVenta().doubleValue());
        plato.setCostoProduccion(datos.getCostoProduccion().doubleValue());
        plato.setUnidadVenta(unidad);

        // PUT conserva el estado activo/inactivo actual.
        return toDTO(platoRepository.save(plato));
    }

    // ==========================================
    // HITO 3 - PATCH: ACTIVAR / DESACTIVAR
    // ==========================================

    @Transactional
    public PlatoFormDTO cambiarEstadoPlatoApi(
            Long idPlato,
            boolean activo) {

        validarIdApi(idPlato);

        Plato plato = platoRepository.findById(idPlato)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe el plato con ID " + idPlato
                ));

        plato.setActivo(activo);

        return toDTO(platoRepository.save(plato));
    }

    // ==========================================
    // HITO 3 - DELETE: ELIMINAR PLATO
    // ==========================================

    @Transactional
    public void eliminarPlatoApi(Long idPlato) {

        validarIdApi(idPlato);

        Plato plato = platoRepository.findById(idPlato)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe el plato con ID " + idPlato
                ));

        if (platoRepository.contarDetallesPorPlato(idPlato) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El plato tiene pedidos históricos. "
                            + "Desactivalo mediante PATCH en lugar de eliminarlo."
            );
        }

        platoRepository.delete(plato);
        platoRepository.flush();
    }

    // ==========================================
    // VALIDACIONES AUXILIARES
    // ==========================================

    private void validarIdApi(Long idPlato) {
        if (idPlato == null || idPlato <= 0) {
            throw new IllegalArgumentException(
                    "El ID del plato debe ser positivo."
            );
        }
    }

    private UnidadVenta buscarUnidadApi(Long idUnidad) {

        if (idUnidad == null || idUnidad <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar una unidad de venta válida."
            );
        }

        UnidadVenta unidad = entityManager.find(
                UnidadVenta.class,
                idUnidad
        );

        if (unidad == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No existe la unidad de venta con ID " + idUnidad
            );
        }

        return unidad;
    }

}
