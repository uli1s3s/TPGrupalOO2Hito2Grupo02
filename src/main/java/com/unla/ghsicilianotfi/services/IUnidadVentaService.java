package com.unla.ghsicilianotfi.services;

import com.unla.ghsicilianotfi.dtos.RegistroUnidadVentaDTO;
import com.unla.ghsicilianotfi.entities.UnidadVenta;

import java.util.List;
import com.unla.ghsicilianotfi.dtos.ReporteMayoresCanonDTO;
import com.unla.ghsicilianotfi.entities.Personal;

import java.math.BigDecimal;
import java.util.Map;
import com.unla.ghsicilianotfi.dtos.RentabilidadNetaDTO;
import com.unla.ghsicilianotfi.dtos.EstadoEmpleadoDTO;
import com.unla.ghsicilianotfi.dtos.ModificacionUnidadVentaDTO;
import java.util.Optional;

public interface IUnidadVentaService {

    // Lista todas las unidades de venta registradas
    List<UnidadVenta> listarUnidades();

    // Registra una unidad (FoodTruck o PuestoDesmontable) junto con su usuario responsable
    UnidadVenta registrarUnidad(RegistroUnidadVentaDTO datos);
    
    // Unidades asignadas a un responsable (por su nombre de usuario)
    List<UnidadVenta> listarPorResponsable(String nombreUsuario);
    
    // Las "cantidad" unidades de un festival que más pagan de canon, de mayor a menor
    List<ReporteMayoresCanonDTO> unidadesConMayorCanon(Long idFestival, int cantidad);
    
    // Empleados activos que no estAn asignados a ninguna unidad
    List<Personal> listarEmpleadosDisponibles();

    // El responsable asigna un empleado disponible a una de sus unidades
    void asignarEmpleado(Long idUnidad, Long idPersonal, String nombreResponsable);

    // El responsable quita un empleado de una de sus unidades
    void quitarEmpleado(Long idUnidad, Long idPersonal, String nombreResponsable);

    // Canon que paga la unidad en cada uno de sus festivales (nombre del festival -> canon)
    Map<String, BigDecimal> calcularCanonPorFestival(Long idUnidad);
    
    // Unidades de venta que participan de un festival
    List<UnidadVenta> listarPorFestival(Long idFestival);
    
    // Rentabilidad neta de una unidad del responsable en uno de sus festivales
    RentabilidadNetaDTO calcularRentabilidadNeta(Long idUnidad, Long idFestival, String nombreResponsable);

    // Saca al empleado de la unidad en la que esta asignado (si esta en alguna)
    void desasignarEmpleado(Long idPersonal);
    
    // Todo el personal con su estado (libre, ocupado en una unidad o dado de baja),
    // filtrado por nombre, apellido o DNI (si la busqueda viene vacia, trae todos)
    List<EstadoEmpleadoDTO> listarPersonalConEstado(String busqueda);
    
    // El responsable reactiva un empleado dado de baja y lo asigna a una de sus unidades
    // (nueva contraseña temporal + aviso por mail)
    void reactivarYAsignarEmpleado(Long idUnidad, Long idPersonal, String nombreResponsable);
    
    // Unidades filtradas por festival, tipo, superficie minima, electricidad y carpas minimas
    // Todos los filtros son opcionales: el que llega en null no se aplica
    List<UnidadVenta> filtrarUnidades(Long idFestival, String tipo, Float superficieMinima,
                                      Boolean electricidad, Integer cantidadCarpasMinima);
    // Modifica los datos editables de una unidad (nombre, superficie y los datos propios de su tipo).
    // Devuelve Optional vacio si no existe una unidad con ese id.
    Optional<UnidadVenta> modificarUnidad(Long idUnidad, ModificacionUnidadVentaDTO datos);
    
    // Busca una unidad por su id (Optional vacio si no existe)
    Optional<UnidadVenta> buscarPorId(Long idUnidad);
    
    // Inscribe una unidad existente en otro festival (activo y vigente)
    // Devuelve Optional vacio si no existe la unidad
    Optional<UnidadVenta> inscribirEnFestival(Long idUnidad, Long idFestival);
    
    // Desinscribe una unidad de un festival. No se permite si el festival ya termino, si la unidad
    // tiene pedidos o liquidaciones en el, o si es el unico festival de la unidad
    // Devuelve Optional vacio si no existe la unidad
    Optional<UnidadVenta> desinscribirDeFestival(Long idUnidad, Long idFestival);
    
    // Elimina fisicamente una unidad. Devuelve false si no existe
    // Si la unidad tiene pedidos, platos, cierres de caja o liquidaciones, la base rechaza el borrado
    boolean eliminarUnidad(Long idUnidad);
    
}

