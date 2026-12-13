# Epicentro Gourmet – TP Grupal OO2 Hito 3

## API REST - Documentación con Swagger

La aplicación expone una API REST bajo la ruta `/api/v1` documentada interactivamente con **OpenAPI 3** y **Springdoc Swagger UI**.

- **URL de acceso a Swagger UI:** [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- **Especificación OpenAPI (JSON):** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

### Manejo global de errores (`ApiExceptionHandler`)

Todos los controladores bajo `controllers.api.v1` comparten un `@RestControllerAdvice` que unifica las respuestas JSON de error (`timestamp`, `status`, `error`, `mensaje` y `detalles`):

- `400 Bad Request`: errores de reglas de negocio (`IllegalArgumentException`), validaciones de DTOs (`@Valid`) o JSON mal formado.
- `409 Conflict`: violaciones de integridad referencial en base de datos (`DataIntegrityViolationException`).

### Endpoints por Integrante

#### Dylan Thomas Lopez
- **Funcionalidad:** Gestión y consulta de Cocineros.
- **Endpoint POST:** `POST /api/v1/cocineros`
  - **Descripción:** Registra un nuevo cocinero en el sistema. Valida mayoría de edad (mínimo 18 años), unicidad de DNI en todo el personal, unicidad de correo electrónico y existencia de la categoría gastronómica seleccionada. Genera automáticamente una cuenta de usuario con rol `EMPLEADO`, contraseña aleatoria de 8 caracteres y envía las credenciales por correo electrónico.
  - **Ejemplo de Payload (Request Body JSON):**
    ```json
    {
      "nombre": "Carlos",
      "apellido": "Gomez",
      "dni": "40111222",
      "fechaNacimiento": "1995-04-12",
      "fechaIngreso": "2024-01-15",
      "sueldoBase": 750000.0,
      "activo": true,
      "especialidad": "Parrilla",
      "idCategoria": 1,
      "email": "carlos.gomez@test.com"
    }
    ```
- **Endpoint GET con Filtros (Requisito Hito 3):** `GET /api/v1/cocineros/filtrar`
  - **Descripción:** Permite consultar y filtrar la lista de cocineros mediante Query Parameters combinables (todos opcionales).
  - **Parámetros de búsqueda disponibles:**
    - `texto` (*String*, opcional): Búsqueda parcial insensible a mayúsculas/minúsculas que coincide con el nombre o apellido del cocinero (ej. `Carlos` o `Gomez`).
    - `idCategoria` (*Long*, opcional): ID de la categoría gastronómica asignada (ej. `1`). Se pueden consultar las categorías disponibles en `/api/v1/categorias-cocinero`.
    - `activo` (*Boolean*, opcional): Filtra por estado de actividad laboral (`true` para activos, `false` para inactivos / dados de baja).
    - `sueldoMinimo` (*Double*, opcional): Filtra cocineros con un sueldo base mayor o igual al valor indicado (ej. `500000.0`).

- **Otros Endpoints GET de Cocineros:**
  - `GET /api/v1/cocineros`: Listado general de cocineros. Admite el query parameter opcional `soloActivos` (*Boolean*, por defecto `false`) para filtrar únicamente los empleados activos.
  - `GET /api/v1/cocineros/{id}`: Retorna el detalle completo de un cocinero según su ID único (404 si no existe).
  - `GET /api/v1/cocineros/categoria/{idCategoria}`: Retorna el listado de cocineros pertenecientes a una categoría gastronómica específica.

- **Endpoints adicionales de gestión (Ciclo de vida / CRUD):**
  - `PUT /api/v1/cocineros/{id}`: Actualización de datos personales y laborales del cocinero.
  - `PATCH /api/v1/cocineros/{id}/baja`: Baja lógica del cocinero y deshabilitación de sus credenciales de acceso.
  - `PATCH /api/v1/cocineros/{id}/alta`: Reactivación lógica del cocinero y rehabilitación de sus credenciales de acceso.
  - `DELETE /api/v1/cocineros/{id}`: Eliminación física del registro de cocinero en la base de datos.

##### Gestión y consulta de Cajeros
- **Endpoint POST:** `POST /api/v1/cajeros`
  - **Descripción:** Registra un nuevo cajero en el sistema. Valida mayoría de edad (mínimo 18 años), unicidad de DNI en todo el personal y unicidad de correo electrónico. Genera automáticamente una cuenta de usuario con rol `EMPLEADO`, contraseña aleatoria de 8 caracteres y envía las credenciales por correo electrónico.
  - **Ejemplo de Payload (Request Body JSON):**
    ```json
    {
      "nombre": "Laura",
      "apellido": "Fernández",
      "dni": "38222111",
      "fechaNacimiento": "1996-07-20",
      "fechaIngreso": "2024-02-01",
      "sueldoBase": 700000.0,
      "activo": true,
      "turno": "MAÑANA",
      "email": "laura.fernandez@test.com"
    }
    ```
- **Endpoint GET con Filtros (Requisito Hito 3):** `GET /api/v1/cajeros/filtrar`
  - **Descripción:** Permite consultar y filtrar la lista de cajeros mediante Query Parameters combinables (todos opcionales).
  - **Parámetros de búsqueda disponibles:**
    - `texto` (*String*, opcional): Búsqueda parcial insensible a mayúsculas/minúsculas que coincide con el nombre o apellido del cajero (ej. `Laura`).
    - `turno` (*String*, opcional): Turno laboral asignado (`MAÑANA`, `TARDE` o `NOCHE`).
    - `activo` (*Boolean*, opcional): Filtra por estado de actividad laboral (`true` para activos, `false` para inactivos / dados de baja).
    - `sueldoMinimo` (*Double*, opcional): Filtra cajeros con un sueldo base mayor o igual al valor indicado (ej. `500000.0`).

- **Otros Endpoints GET de Cajeros:**
  - `GET /api/v1/cajeros`: Listado general de cajeros. Admite el query parameter opcional `soloActivos` (*Boolean*, por defecto `false`) para filtrar únicamente los empleados activos.
  - `GET /api/v1/cajeros/{id}`: Retorna el detalle completo de un cajero según su ID único (404 si no existe).
  - `GET /api/v1/cajeros/turno/{turno}`: Retorna el listado de cajeros pertenecientes a un turno específico.

- **Endpoints adicionales de gestión (Ciclo de vida / CRUD):**
  - `PUT /api/v1/cajeros/{id}`: Actualización de datos personales y laborales del cajero.
  - `PATCH /api/v1/cajeros/{id}/baja`: Baja lógica del cajero y deshabilitación de sus credenciales de acceso.
  - `PATCH /api/v1/cajeros/{id}/alta`: Reactivación lógica del cajero y rehabilitación de sus credenciales de acceso.
  - `DELETE /api/v1/cajeros/{id}`: Eliminación física del registro de cajero en la base de datos.

##### Gestión y consulta de Categorías de Cocinero
- **Endpoints disponibles:**
  - `GET /api/v1/categorias-cocinero`: Listado completo de categorías gastronómicas disponibles (útil para obtener los IDs válidos al dar de alta un cocinero).
  - `GET /api/v1/categorias-cocinero/{id}`: Detalle de una categoría según su ID único.
  - `POST /api/v1/categorias-cocinero`: Alta de una nueva categoría validando unicidad de nombre. Ejemplo de payload: `{"nombre": "Chef Ejecutivo"}`.
  - `PUT /api/v1/categorias-cocinero/{id}`: Modificación del nombre de una categoría existente.
  - `DELETE /api/v1/categorias-cocinero/{id}`: Eliminación física de una categoría. Si tiene cocineros asociados, rechaza la operación con `400 Bad Request` y un mensaje controlado.

##### Consulta unificada de Personal (Cocineros y Cajeros)
- **Endpoint GET con Filtros:** `GET /api/v1/personal/filtrar`
  - **Descripción:** Permite consultar y filtrar de forma unificada entre cocineros y cajeros mediante Query Parameters combinables (todos opcionales).
  - **Parámetros de búsqueda disponibles:**
    - `busqueda` (*String*, opcional): Búsqueda parcial insensible a mayúsculas/minúsculas sobre nombre, apellido o DNI.
    - `tipo` (*String*, opcional): Filtra por tipo de empleado (`COCINERO`, `CAJERO` o `TODOS`).
    - `activo` (*Boolean*, opcional): Filtra por estado de actividad laboral (`true` para activos, `false` para inactivos).
    - `sueldoMinimo` (*Double*, opcional): Filtra empleados con sueldo base mayor o igual al valor indicado.
    - `idCategoria` (*Long*, opcional): Filtra cocineros pertenecientes a una categoría específica.
    - `turno` (*String*, opcional): Filtra cajeros pertenecientes a un turno (`MAÑANA`, `TARDE` o `NOCHE`).
- **Otros Endpoints GET de Personal:**
  - `GET /api/v1/personal`: Listado unificado de cocineros y cajeros. Admite el parámetro opcional `soloActivos` (*Boolean*, por defecto `false`).
  - `GET /api/v1/personal/{id}`: Retorna el detalle de un empleado (cocinero o cajero) según su ID único (`404` si no existe).


#### Ulises Matias Izquierdo

**Funcionalidad:** Registro y consulta de pedidos.

**Controlador:** `PedidoRestController`

#### Registrar pedido

- **Endpoint POST:** `POST /api/v1/pedidos`
- **Descripción:** Permite registrar un pedido indicando el usuario del empleado, el festival, la unidad de venta y los platos solicitados.
- Reutiliza las validaciones de `PedidoService` del Hito 2.
- Comprueba el festival, la unidad, el empleado, los platos y el estado de la caja.
- Utiliza `@Valid` para validar los datos obligatorios.
- **Respuesta exitosa:** `201 Created`.

**Ejemplo de Payload (Request Body JSON):**

```json
{
  "username": "valeria.medina@epicentro.com",
  "idFestival": 2,
  "idUnidad": 6,
  "detalles": [
    {
      "idPlato": 11,
      "cantidad": 2
    }
  ]
}
```

#### Consultar pedidos con filtros

- **Endpoint GET:** `GET /api/v1/pedidos`
- **Descripción:** Permite consultar pedidos mediante cinco parámetros opcionales y combinables.

**Parámetros disponibles:**

- `idPedido` (*Long*): ID del pedido.
- `idFestival` (*Long*): ID del festival.
- `idUnidad` (*Long*): ID de la unidad de venta.
- `desde` (*LocalDate*): fecha inicial.
- `hasta` (*LocalDate*): fecha final.

**Ejemplo de consulta:**

`GET /api/v1/pedidos?idPedido=204&idFestival=2&idUnidad=6`

**Respuestas HTTP:**

- `200 OK`: consulta realizada correctamente.
- `400 Bad Request`: parámetros inválidos.
- `404 Not Found`: no se encontraron coincidencias para el ID indicado.

Ambos endpoints están documentados mediante Swagger,
incluyendo descripciones, ejemplos JSON y códigos HTTP.

**Pull Request:** [#40 - API REST de Pedidos](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/40)

