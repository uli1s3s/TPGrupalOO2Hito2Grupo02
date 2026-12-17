package com.unla.ghsicilianotfi.services.implementation;

import com.unla.ghsicilianotfi.dtos.RegistroUnidadVentaDTO;

import com.unla.ghsicilianotfi.entities.FoodTruck;
import com.unla.ghsicilianotfi.entities.PuestoDesmontable;
import com.unla.ghsicilianotfi.entities.Rol;
import com.unla.ghsicilianotfi.entities.UnidadVenta;
import com.unla.ghsicilianotfi.entities.Usuario;
import com.unla.ghsicilianotfi.repositories.IRolRepository;
import com.unla.ghsicilianotfi.repositories.IUnidadVentaRepository;
import com.unla.ghsicilianotfi.repositories.IUsuarioRepository;
import com.unla.ghsicilianotfi.services.IUnidadVentaService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.unla.ghsicilianotfi.configuration.ParametrosCanon;
import com.unla.ghsicilianotfi.dtos.ReporteMayoresCanonDTO;

import java.util.ArrayList;
import java.util.Comparator;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import com.unla.ghsicilianotfi.entities.Festival;
import com.unla.ghsicilianotfi.repositories.IFestivalRepository;

import com.unla.ghsicilianotfi.entities.Costo;
import com.unla.ghsicilianotfi.entities.TipoCostoFestival;
import com.unla.ghsicilianotfi.entities.TipoUnidadAplicable;
import com.unla.ghsicilianotfi.helpers.TarifaCanon;

import com.unla.ghsicilianotfi.entities.Personal;
import com.unla.ghsicilianotfi.dtos.RentabilidadNetaDTO;
import com.unla.ghsicilianotfi.services.IVerificacionEmailService;

import java.math.RoundingMode;

import java.util.LinkedHashMap;
import java.util.Map;
import java.math.BigDecimal;

import java.time.LocalDate;
import com.unla.ghsicilianotfi.dtos.EstadoEmpleadoDTO;
import com.unla.ghsicilianotfi.entities.Cocinero;
import java.util.HashMap;
import com.unla.ghsicilianotfi.services.IEmailService;
import java.util.UUID;
import com.unla.ghsicilianotfi.dtos.ModificacionUnidadVentaDTO;

@Service("unidadVentaService")
public class UnidadVentaService implements IUnidadVentaService {

    private static final String TIPO_FOOD_TRUCK = "FOOD_TRUCK";
    private static final String TIPO_PUESTO = "PUESTO_DESMONTABLE";
    private static final String ROL_RESPONSABLE = "RESPONSABLE";
    // Lógica de validación propia del código: 2 letras del tipo + 8 dígitos (10 caracteres)
    private static final String FORMATO_CODIGO = "^(FT|PD)\\d{8}$";
    private final ParametrosCanon parametrosCanon;

    private final IUnidadVentaRepository unidadVentaRepository;
    private final IUsuarioRepository usuarioRepository;
    private final IRolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final IFestivalRepository festivalRepository;
    private final IVerificacionEmailService verificacionEmailService;
    private final IEmailService emailService;

    public UnidadVentaService(IUnidadVentaRepository unidadVentaRepository,
            IUsuarioRepository usuarioRepository,
            IRolRepository rolRepository,
            PasswordEncoder passwordEncoder,
            ParametrosCanon parametrosCanon,
            IFestivalRepository festivalRepository,
            IVerificacionEmailService verificacionEmailService,
            IEmailService emailService) {
        this.unidadVentaRepository = unidadVentaRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.parametrosCanon = parametrosCanon;
        this.festivalRepository = festivalRepository;
        this.verificacionEmailService = verificacionEmailService;
        this.emailService = emailService;
    }

    @Override
    public List<UnidadVenta> listarUnidades() {
        return unidadVentaRepository.findAll();
    }
    
    @Override
    @Transactional(readOnly = true)
    public Optional<UnidadVenta> buscarPorId(Long idUnidad) {
        return unidadVentaRepository.findById(idUnidad);
    }
    
    @Override
    public List<UnidadVenta> listarPorResponsable(String nombreUsuario) {
        return unidadVentaRepository.findByResponsable_Nombre(nombreUsuario);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<EstadoEmpleadoDTO> listarPersonalConEstado(String busqueda) {

        // 1) Armo un mapa: id del empleado -> unidad donde trabaja
        Map<Long, UnidadVenta> unidadDeCadaEmpleado = new HashMap<>();
        for (UnidadVenta unidad : unidadVentaRepository.buscarUnidadesConEmpleados()) {
            for (Personal empleado : unidad.getEmpleados()) {
                unidadDeCadaEmpleado.put(empleado.getIdPersonal(), unidad);
            }
        }

        // 2) Recorro todo el personal y le calculo el estado a cada uno
        List<EstadoEmpleadoDTO> resultado = new ArrayList<>();
        for (Personal empleado : unidadVentaRepository.buscarTodoElPersonal()) {

            if (!coincideBusqueda(empleado, busqueda)) {
                continue;
            }

            UnidadVenta unidad = unidadDeCadaEmpleado.get(empleado.getIdPersonal());

            String estado;
            if (!empleado.isActivo()) {
                estado = EstadoEmpleadoDTO.DADO_DE_BAJA;
            } else if (unidad != null) {
                estado = EstadoEmpleadoDTO.OCUPADO;
            } else {
                estado = EstadoEmpleadoDTO.LIBRE;
            }

            // La unidad solo se informa si el empleado está trabajando ahí
            boolean estaOcupado = EstadoEmpleadoDTO.OCUPADO.equals(estado);

            resultado.add(new EstadoEmpleadoDTO(
                    empleado.getIdPersonal(),
                    empleado.getNombre(),
                    empleado.getApellido(),
                    empleado.getDni(),
                    (empleado instanceof Cocinero) ? "Cocinero" : "Cajero",
                    empleado.getCredenciales() != null ? empleado.getCredenciales().getEmail() : "-",
                    estado,
                    estaOcupado ? unidad.getIdUnidad() : null,
                    estaOcupado ? unidad.getNombreComercial() : null));
        }

        return resultado;
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<UnidadVenta> listarPorFestival(Long idFestival) {
        return unidadVentaRepository.findDistinctByFestivales_IdFestival(idFestival);
    }

    @Override
    @Transactional
    public UnidadVenta registrarUnidad(RegistroUnidadVentaDTO datos) {

        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la unidad son obligatorios");
        }
        
        // 0. El festival tiene que existir y estar activo
        Festival festival = buscarFestivalActivo(datos.getIdFestival());

        // 1. Crear segun el tipo elegido
        UnidadVenta unidad = crearSegunTipo(datos);

        // 2. Datos comunes
        unidad.setNombreComercial(datos.getNombreComercial().trim());
        unidad.setSuperficieM2(datos.getSuperficieM2());
        unidad.getFestivales().add(festival);

        // 3. Codigo unico generado por el sistema (FT00000001, PD00000001, ...)
        unidad.setCodigoUnico(generarCodigoUnico(unidad));

        // 4. Crear y asociar el usuario responsable
        unidad.setResponsable(crearResponsable(datos));

        // 5. Guardar la unidad
        UnidadVenta guardada = unidadVentaRepository.save(unidad);

        // 6. Enviar el codigo para que el responsable verifique su email
        //    (la cuenta queda inactiva hasta que lo ingrese)
        verificacionEmailService.generarYEnviarCodigo(guardada.getResponsable());
        
        return guardada;
    }

    // =====================================================
    // Crea un FoodTruck o un PuestoDesmontable con sus datos propios
    // =====================================================
    private UnidadVenta crearSegunTipo(RegistroUnidadVentaDTO datos) {

        if (TIPO_FOOD_TRUCK.equals(datos.getTipoUnidad())) {

            if (datos.getPatente() == null || datos.getPatente().isBlank()) {
                throw new IllegalArgumentException("La patente es obligatoria para un food truck");
            }
            if (datos.getElectricidad() == null) {
                throw new IllegalArgumentException("Indicá si el food truck requiere electricidad");
            }

            FoodTruck foodTruck = new FoodTruck();
            foodTruck.setPatente(datos.getPatente().trim().toUpperCase(Locale.ROOT));
            foodTruck.setElectricidad(datos.getElectricidad());
            return foodTruck;
        }

        if (TIPO_PUESTO.equals(datos.getTipoUnidad())) {

            if (datos.getCantidadCarpas() == null || datos.getCantidadCarpas() < 1) {
                throw new IllegalArgumentException("La cantidad de carpas debe ser al menos 1");
            }
            if (datos.getTiempoMontajeMinutos() == null || datos.getTiempoMontajeMinutos() < 1) {
                throw new IllegalArgumentException("El tiempo de montaje debe ser al menos 1 minuto");
            }

            PuestoDesmontable puesto = new PuestoDesmontable();
            puesto.setCantidadCarpas(datos.getCantidadCarpas());
            puesto.setTiempoMontajeMinutos(datos.getTiempoMontajeMinutos());
            return puesto;
        }

        throw new IllegalArgumentException("El tipo de unidad seleccionado no es válido");
    }
    
    // =====================================================
    // Validacion de carga: solo se puede registrar en un festival activo y vigente
    // =====================================================
    private Festival buscarFestivalActivo(Long idFestival) {

        if (idFestival == null) {
            throw new IllegalArgumentException("Seleccioná el festival en el que vas a participar");
        }

        Festival festival = festivalRepository.findById(idFestival)
                .orElseThrow(() -> new IllegalArgumentException("El festival seleccionado no existe"));

        if (!festival.isActivo()) {
            throw new IllegalArgumentException("Solo podés registrarte en un festival activo");
        }

        if (festival.getFechaFin().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("El festival seleccionado ya finalizó");
        }

        return festival;
    }
    
    // =====================================================
    // Genera el siguiente codigo segun el tipo: prefijo + numero de 8 dígitos
    // =====================================================
    private String generarCodigoUnico(UnidadVenta unidad) {

        String prefijo = unidad.getPrefijoCodigo();
        int siguienteNumero = 1;

        // Buscar el ultimo codigo cargado con ese prefijo y sumarle 1
        Optional<UnidadVenta> ultima = unidadVentaRepository
                .findTopByCodigoUnicoStartingWithOrderByCodigoUnicoDesc(prefijo);

        if (ultima.isPresent() && esCodigoValido(ultima.get().getCodigoUnico())) {
            String numero = ultima.get().getCodigoUnico().substring(prefijo.length());
            siguienteNumero = Integer.parseInt(numero) + 1;
        }

        String codigo = prefijo + String.format("%08d", siguienteNumero);

        // Validacion propia antes de guardar
        if (!esCodigoValido(codigo)) {
            throw new IllegalArgumentException("El código generado no tiene un formato válido: " + codigo);
        }
        if (unidadVentaRepository.existsByCodigoUnico(codigo)) {
            throw new IllegalArgumentException("No se pudo generar un código único. Intentá nuevamente.");
        }

        return codigo;
    }

    // El código debe tener 10 caracteres: FT o PD seguido de 8 dígitos
    private boolean esCodigoValido(String codigo) {
        return codigo != null && codigo.matches(FORMATO_CODIGO);
    }

    // =====================================================
    // Crea el usuario responsable (email = nombre de usuario)
    // =====================================================
    private Usuario crearResponsable(RegistroUnidadVentaDTO datos) {

        String email = datos.getEmailResponsable().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.findByNombreConRol(email).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con el email: " + email);
        }

        Rol rolResponsable = rolRepository.findByNombreIgnoreCase(ROL_RESPONSABLE)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el rol RESPONSABLE. Ejecutá el script de datos de prueba."));
        
        Usuario responsable = new Usuario();
        responsable.setNombre(email);
        responsable.setEmail(email);
        responsable.setContrasena(passwordEncoder.encode(datos.getContrasenaResponsable()));
        // Queda inactivo hasta que verifique su email con el codigo
        responsable.setActivo(false);
        responsable.setRol(rolResponsable);

        return usuarioRepository.save(responsable);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<ReporteMayoresCanonDTO> unidadesConMayorCanon(Long idFestival, int cantidad) {

        if (cantidad < 1) {
            throw new IllegalArgumentException("La cantidad de unidades debe ser al menos 1");
        }
        if (idFestival == null) {
            throw new IllegalArgumentException("Seleccioná un festival");
        }

        Festival festival = festivalRepository.findById(idFestival)
                .orElseThrow(() -> new IllegalArgumentException("El festival seleccionado no existe"));

        // 1. Calcular el canon de cada unidad DEL festival, con los costos DE ESE festival
        List<ReporteMayoresCanonDTO> reporte = new ArrayList<>();

        for (UnidadVenta unidad : festival.getUnidades()) {
            reporte.add(new ReporteMayoresCanonDTO(
                    unidad.getNombreComercial(),
                    unidad.getCodigoUnico(),
                    unidad.getTipo(),
                    unidad.calcularCanon(armarTarifa(unidad, festival))
            ));
        }

        // 2. Ordenar de mayor a menor canon
        reporte.sort(Comparator.comparing(ReporteMayoresCanonDTO::getCanon).reversed());

        // 3. Devolver solo las primeras "cantidad" unidades
        if (reporte.size() > cantidad) {
            return new ArrayList<>(reporte.subList(0, cantidad));
        }
        return reporte;
    }
    
    // =====================================================
    // RENTABILIDAD NETA = (ventas - costo de platos) - sueldos - canon
    // =====================================================
    @Override
    @Transactional(readOnly = true)
    public RentabilidadNetaDTO calcularRentabilidadNeta(Long idUnidad, Long idFestival, String nombreResponsable) {

        // 1. La unidad tiene que ser del responsable que inició sesión
        UnidadVenta unidad = buscarUnidadDelResponsable(idUnidad, nombreResponsable);

        // 2. La unidad tiene que participar del festival elegido
        if (idFestival == null) {
            throw new IllegalArgumentException("Seleccioná un festival");
        }

        Festival festival = null;
        for (Festival f : unidad.getFestivales()) {
            if (f.getIdFestival().equals(idFestival)) {
                festival = f;
            }
        }

        if (festival == null) {
            throw new IllegalArgumentException("La unidad no participa del festival seleccionado");
        }

        // 3. Ventas y costo de los platos vendidos
        BigDecimal ventas = aDinero(unidadVentaRepository.sumarVentas(idUnidad, idFestival));
        BigDecimal costoPlatos = aDinero(unidadVentaRepository.sumarCostoPlatos(idUnidad, idFestival));
        BigDecimal gananciaBruta = ventas.subtract(costoPlatos);

        // 4. Se restan obligatoriamente los sueldos y el canon
        BigDecimal sueldos = aDinero(unidadVentaRepository.sumarSueldos(idUnidad, idFestival));
        BigDecimal canon = unidad.calcularCanon(armarTarifa(unidad, festival));

        BigDecimal rentabilidadNeta = gananciaBruta.subtract(sueldos).subtract(canon);

        return new RentabilidadNetaDTO(
                unidad.getIdUnidad(),
                unidad.getNombreComercial(),
                unidad.getCodigoUnico(),
                festival.getIdFestival(),
                festival.getNombre(),
                ventas,
                costoPlatos,
                gananciaBruta,
                sueldos,
                canon,
                rentabilidadNeta
        );
    }

    // Pasa un importe que viene de la base (double) a BigDecimal con 2 decimales
    private BigDecimal aDinero(Double valor) {
        if (valor == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
    }
    
    // =====================================================
    // MI UNIDAD: empleados disponibles, asignar, quitar y canon
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Personal> listarEmpleadosDisponibles() {
        return unidadVentaRepository.buscarEmpleadosDisponibles();
    }

    @Override
    @Transactional
    public void asignarEmpleado(Long idUnidad, Long idPersonal, String nombreResponsable) {

        UnidadVenta unidad = buscarUnidadDelResponsable(idUnidad, nombreResponsable);

        Personal empleado = unidadVentaRepository.buscarEmpleadoPorId(idPersonal)
                .orElseThrow(() -> new IllegalArgumentException("El empleado no existe"));

        // Solo empleados activos
        if (!empleado.isActivo()) {
            throw new IllegalArgumentException("No se puede asignar un empleado dado de baja");
        }

        // Disponibilidad: un empleado solo puede trabajar en una unidad
        if (unidadVentaRepository.existsByEmpleados_IdPersonal(idPersonal)) {
        	   throw new IllegalArgumentException("El empleado ya está asignado a una unidad de venta");
        }

        unidad.getEmpleados().add(empleado);
        unidadVentaRepository.save(unidad);
    }

    @Override
    @Transactional
    public void quitarEmpleado(Long idUnidad, Long idPersonal, String nombreResponsable) {

        UnidadVenta unidad = buscarUnidadDelResponsable(idUnidad, nombreResponsable);

        boolean quitado = unidad.getEmpleados()
                .removeIf(empleado -> empleado.getIdPersonal().equals(idPersonal));

        if (!quitado) {
            throw new IllegalArgumentException("El empleado no pertenece a esta unidad");
        }

        unidadVentaRepository.save(unidad);
    }
    
    @Override
    @Transactional
    public void desasignarEmpleado(Long idPersonal) {
        // Si el empleado esta en alguna unidad, se lo saca de su lista (id_unidad queda en NULL)
        unidadVentaRepository.findByEmpleados_IdPersonal(idPersonal).ifPresent(unidad -> {
            unidad.getEmpleados().removeIf(empleado -> empleado.getIdPersonal().equals(idPersonal));
            unidadVentaRepository.save(unidad);
        });
    }
    
    @Override
    @Transactional
    public void reactivarYAsignarEmpleado(Long idUnidad, Long idPersonal, String nombreResponsable) {

        UnidadVenta unidad = buscarUnidadDelResponsable(idUnidad, nombreResponsable);

        Personal empleado = unidadVentaRepository.buscarEmpleadoPorId(idPersonal)
                .orElseThrow(() -> new IllegalArgumentException("El empleado no existe"));

        // Solo se reactiva a quien esta dado de baja
        if (empleado.isActivo()) {
            throw new IllegalArgumentException("El empleado ya está activo. Usá el botón Asignar.");
        }

        Usuario usuario = empleado.getCredenciales();
        if (usuario == null) {
            throw new IllegalArgumentException("El empleado no tiene un usuario para ingresar al sistema");
        }

        // 1) Si quedo asignado a alguna unidad antes de la baja, se lo saca de ahi
        desasignarEmpleado(idPersonal);

        // 2) Se reactiva el empleado y su usuario, con una contraseña temporal nueva
        String contrasenaTemporal = UUID.randomUUID().toString().substring(0, 8);
        empleado.setActivo(true);
        usuario.setActivo(true);
        usuario.setContrasena(passwordEncoder.encode(contrasenaTemporal));

        // 3) Se asigna a la unidad del responsable
        unidad.getEmpleados().add(empleado);
        unidadVentaRepository.save(unidad);

        // 4) Se le avisa por mail con sus nuevos datos de acceso
        emailService.enviarAvisoReactivacion(usuario.getEmail(), usuario.getNombre(),
                contrasenaTemporal, unidad.getNombreComercial());
    }
    
    @Override
    @Transactional(readOnly = true)
    public Map<String, BigDecimal> calcularCanonPorFestival(Long idUnidad) {

        UnidadVenta unidad = unidadVentaRepository.findById(idUnidad)
                .orElseThrow(() -> new IllegalArgumentException("La unidad de venta no existe"));

        // LinkedHashMap mantiene el orden en que se agregan los festivales
        Map<String, BigDecimal> canones = new LinkedHashMap<>();

        for (Festival festival : unidad.getFestivales()) {
            canones.put(festival.getNombre(), unidad.calcularCanon(armarTarifa(unidad, festival)));
        }

        return canones;
    }

    // La unidad tiene que existir y estar a cargo del responsable que inicio sesión
    private UnidadVenta buscarUnidadDelResponsable(Long idUnidad, String nombreResponsable) {

        UnidadVenta unidad = unidadVentaRepository.findById(idUnidad)
                .orElseThrow(() -> new IllegalArgumentException("La unidad de venta no existe"));

        if (!unidad.getResponsable().getNombre().equals(nombreResponsable)) {
            throw new IllegalArgumentException("No podés modificar una unidad que no está a tu cargo");
        }

        return unidad;
    }
    
    // =====================================================
    // Arma la tarifa de canon de una unidad segun los costos de UN festival
    // =====================================================
    private TarifaCanon armarTarifa(UnidadVenta unidad, Festival festival) {

        BigDecimal costoPorM2 = buscarMonto(festival, TipoCostoFestival.POR_SUPERFICIE,
                unidad, parametrosCanon.getCostoPorM2());

        BigDecimal plusElectricidad = buscarMonto(festival, TipoCostoFestival.USO_ELECTRICIDAD,
                unidad, parametrosCanon.getPlusElectricidad());

        BigDecimal descuentoMontaje = buscarMonto(festival, TipoCostoFestival.POR_MONTAJE,
                unidad, parametrosCanon.getDescuentoPorMinutoMontaje());

        return new TarifaCanon(costoPorM2, plusElectricidad, descuentoMontaje);
    }

    // Monto de un tipo de costo del festival:
    // - si el festival lo tiene y aplica a esta unidad -> el monto del festival
    // - si lo tiene pero es para el otro tipo de unidad -> 0
    // - si el festival no lo configuro -> el valor por defecto del enunciado
    private BigDecimal buscarMonto(Festival festival, TipoCostoFestival tipo,
                                   UnidadVenta unidad, BigDecimal valorPorDefecto) {
        if (festival == null) {
            return valorPorDefecto;
        }

        for (Costo costo : festival.getCostos()) {
            if (costo.getTipoCosto() == tipo) {
                if (aplicaA(costo.getTipoUnidadAplicable(), unidad)) {
                    return costo.getMonto();
                }
                return BigDecimal.ZERO;
            }
        }

        return valorPorDefecto;
    }

    // ¿El costo aplica a este tipo de unidad?
    private boolean aplicaA(TipoUnidadAplicable aplicable, UnidadVenta unidad) {
        if (aplicable == TipoUnidadAplicable.TODAS) {
            return true;
        }
        if (aplicable == TipoUnidadAplicable.FOOD_TRUCK) {
            return unidad instanceof FoodTruck;
        }
        if (aplicable == TipoUnidadAplicable.PUESTO_DESMONTABLE) {
            return unidad instanceof PuestoDesmontable;
        }
        return false;
    }
    
    // True si el empleado coincide con lo buscado (nombre, apellido o DNI). Sin busqueda, coinciden todos.
    private boolean coincideBusqueda(Personal empleado, String busqueda) {
        if (busqueda == null || busqueda.isBlank()) {
            return true;
        }
        String texto = busqueda.trim().toLowerCase(Locale.ROOT);
        return empleado.getNombre().toLowerCase(Locale.ROOT).contains(texto)
                || empleado.getApellido().toLowerCase(Locale.ROOT).contains(texto)
                || empleado.getDni().contains(texto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<UnidadVenta> filtrarUnidades(Long idFestival, String tipo, Float superficieMinima,
                                             Boolean electricidad, Integer cantidadCarpasMinima) {

        // Normalizar el tipo: " food_truck " -> "FOOD_TRUCK" (vacio = sin filtro)
        String tipoFiltro = (tipo == null || tipo.isBlank())
                ? null
                : tipo.trim().toUpperCase(Locale.ROOT);

        // Validar los parametros recibidos
        if (tipoFiltro != null
                && !TIPO_FOOD_TRUCK.equals(tipoFiltro)
                && !TIPO_PUESTO.equals(tipoFiltro)) {
            throw new IllegalArgumentException("El tipo debe ser FOOD_TRUCK o PUESTO_DESMONTABLE");
        }
        if (superficieMinima != null && superficieMinima < 0) {
            throw new IllegalArgumentException("La superficie minima no puede ser negativa");
        }
        if (cantidadCarpasMinima != null && cantidadCarpasMinima < 1) {
            throw new IllegalArgumentException("La cantidad minima de carpas debe ser al menos 1");
        }
        if (idFestival != null && !festivalRepository.existsById(idFestival)) {
            throw new IllegalArgumentException("No existe un festival con id " + idFestival);
        }

        // Punto de partida: reutilizamos los listados que ya existian
        List<UnidadVenta> unidades = (idFestival != null)
                ? listarPorFestival(idFestival)
                : listarUnidades();

        // Aplicar el resto de los filtros (cada uno se saltea si vino null)
        return unidades.stream()
                .filter(u -> tipoFiltro == null
                        || (TIPO_FOOD_TRUCK.equals(tipoFiltro) && u instanceof FoodTruck)
                        || (TIPO_PUESTO.equals(tipoFiltro) && u instanceof PuestoDesmontable))
                .filter(u -> superficieMinima == null
                        || u.getSuperficieM2() >= superficieMinima)
                .filter(u -> electricidad == null
                        || (u instanceof FoodTruck ft && electricidad.equals(ft.getElectricidad())))
                .filter(u -> cantidadCarpasMinima == null
                        || (u instanceof PuestoDesmontable p && p.getCantidadCarpas() >= cantidadCarpasMinima))
                .sorted(Comparator.comparing(UnidadVenta::getNombreComercial))
                .toList();
    }
    
    @Override
    @Transactional
    public Optional<UnidadVenta> modificarUnidad(Long idUnidad, ModificacionUnidadVentaDTO datos) {

        //Buscar la unidad (si no existe, devolvemos la caja vacia)
        Optional<UnidadVenta> resultado = unidadVentaRepository.findById(idUnidad);
        if (resultado.isEmpty()) {
            return Optional.empty();
        }
        UnidadVenta unidad = resultado.get();

        // Datos comunes
        unidad.setNombreComercial(datos.getNombreComercial().trim());
        unidad.setSuperficieM2(datos.getSuperficieM2());

        //Datos propios del tipo (mismas reglas que en el alta). El tipo no se cambia
        if (unidad instanceof FoodTruck foodTruck) {

            if (datos.getPatente() == null || datos.getPatente().isBlank()) {
                throw new IllegalArgumentException("La patente es obligatoria para un food truck");
            }
            if (datos.getElectricidad() == null) {
                throw new IllegalArgumentException("Indicá si el food truck requiere electricidad");
            }
            foodTruck.setPatente(datos.getPatente().trim().toUpperCase(Locale.ROOT));
            foodTruck.setElectricidad(datos.getElectricidad());

        } else if (unidad instanceof PuestoDesmontable puesto) {

            if (datos.getCantidadCarpas() == null || datos.getCantidadCarpas() < 1) {
                throw new IllegalArgumentException("La cantidad de carpas debe ser al menos 1");
            }
            if (datos.getTiempoMontajeMinutos() == null || datos.getTiempoMontajeMinutos() < 1) {
                throw new IllegalArgumentException("El tiempo de montaje debe ser al menos 1 minuto");
            }
            puesto.setCantidadCarpas(datos.getCantidadCarpas());
            puesto.setTiempoMontajeMinutos(datos.getTiempoMontajeMinutos());
        }

        // Guardar y devolver la unidad modificada dentro de la caja
        return Optional.of(unidadVentaRepository.save(unidad));
    }
    
    @Override
    @Transactional
    public Optional<UnidadVenta> inscribirEnFestival(Long idUnidad, Long idFestival) {

        // La unidad tiene que existir (si no, caja vacia -> 404)
        Optional<UnidadVenta> resultado = unidadVentaRepository.findById(idUnidad);
        if (resultado.isEmpty()) {
            return Optional.empty();
        }
        UnidadVenta unidad = resultado.get();

        // El festival tiene que existir, estar activo y no haber finalizado (misma regla que el alta)
        Festival festival = buscarFestivalActivo(idFestival);

        // No puede estar ya inscripta en ese festival
        boolean yaInscripta = unidad.getFestivales()
                .stream()
                .anyMatch(f -> f.getIdFestival().equals(idFestival));
        if (yaInscripta) {
            throw new IllegalArgumentException("La unidad ya participa del festival " + festival.getNombre());
        }

        // Agregar el festival. UnidadVenta es la duena de la relacion,
        // asi que con esto se graba la fila en festival_unidad
        unidad.getFestivales().add(festival);

        return Optional.of(unidadVentaRepository.save(unidad));
    }
    
    @Override
    @Transactional
    public Optional<UnidadVenta> desinscribirDeFestival(Long idUnidad, Long idFestival) {

        // La unidad tiene que existir (si no, caja vacia -> 404)
        Optional<UnidadVenta> resultado = unidadVentaRepository.findById(idUnidad);
        if (resultado.isEmpty()) {
            return Optional.empty();
        }
        UnidadVenta unidad = resultado.get();

        // El festival tiene que existir
        Festival festival = festivalRepository.findById(idFestival)
                .orElseThrow(() -> new IllegalArgumentException("El festival seleccionado no existe"));

        // La unidad tiene que estar inscripta en ese festival
        Festival inscripcion = unidad.getFestivales()
                .stream()
                .filter(f -> f.getIdFestival().equals(idFestival))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "La unidad no participa del festival " + festival.getNombre()));

        //Si el festival ya termino, esa participacion es historia: no se modifica
        if (festival.getFechaFin().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "El festival " + festival.getNombre() + " ya finalizó: su participación no se puede modificar");
        }

        // Si ya trabajo en ese festival, sacarla dejaria pedidos o liquidaciones sin sentido
        if (unidadVentaRepository.contarPedidosEnFestival(idUnidad, idFestival) > 0) {
            throw new IllegalArgumentException(
                    "La unidad tiene pedidos registrados en el festival " + festival.getNombre()
                            + ": no se puede desinscribir");
        }
        if (unidadVentaRepository.contarLiquidacionesEnFestival(idUnidad, idFestival) > 0) {
            throw new IllegalArgumentException(
                    "La unidad tiene liquidaciones de sueldo en el festival " + festival.getNombre()
                            + ": no se puede desinscribir");
        }

        // Siempre tiene que quedar en al menos un festival (igual que en el alta)
        if (unidad.getFestivales().size() == 1) {
            throw new IllegalArgumentException(
                    "La unidad debe participar en al menos un festival. "
                            + "Para dejar de participar en todos, eliminala.");
        }

        // Quitar el festival desde el lado dueno de la relacion
        unidad.getFestivales().remove(inscripcion);

        return Optional.of(unidadVentaRepository.save(unidad));
    }
    
    @Override
    @Transactional
    public boolean eliminarUnidad(Long idUnidad) {

        // La unidad tiene que existir (si no, false -> 404)
        Optional<UnidadVenta> resultado = unidadVentaRepository.findById(idUnidad);
        if (resultado.isEmpty()) {
            return false;
        }

        // Borrar la unidad. Hibernate tambien borra sus filas en festival_unidad
        // y deja libres a sus empleados (id_unidad = null), porque esas relaciones son de la unidad
        unidadVentaRepository.delete(resultado.get());

        // Forzar el DELETE ahora: si la base lo rechaza (pedidos, platos, cierres o liquidaciones),
        // el error sale aca adentro y la API responde 409
        unidadVentaRepository.flush();

        return true;
    }
    
}