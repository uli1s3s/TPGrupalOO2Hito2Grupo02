# Epicentro Gourmet – TP Grupal OO2 Hito 3

## API REST - Documentación con Swagger

La aplicación expone una API REST bajo la ruta `/api/v1` documentada interactivamente con **OpenAPI 3** y **Springdoc Swagger UI**.

- **URL de acceso a Swagger UI:** [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- **Especificación OpenAPI (JSON):** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

### Manejo global de errores (`ApiExceptionHandler`)

Todos los controladores bajo `controllers.api.v1` comparten un `@RestControllerAdvice` que unifica las respuestas JSON de error (`timestamp`, `status`, `error`, `mensaje` y `detalles`):

- `400 Bad Request`: errores de reglas de negocio (`IllegalArgumentException`), validaciones de DTOs (`@Valid`) o JSON mal formado.
- `409 Conflict`: violaciones de integridad referencial en base de datos (`DataIntegrityViolationException`).

**Pull Request:** [#39 - Manejo global de errores con @RestControllerAdvice](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/39)

## Aportes por integrante

---

### Dylan Thomas Lopez

**Aporte:** API REST de personal: cocineros, cajeros, categorías gastronómicas y consultas unificadas.

#### Gestión y consulta de Cocineros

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

**Pull Request:** [#35 - API REST de Cocineros](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/35) · [#43 - Eliminación de usuario asociado al borrar personal](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/43)

#### Gestión y consulta de Cajeros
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

**Pull Request:** [#36 - API REST de Cajeros](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/36) · [#43 - Eliminación de usuario asociado al borrar personal](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/43)

#### Gestión y consulta de Categorías de Cocinero
- **Endpoints disponibles:**
  - `GET /api/v1/categorias-cocinero`: Listado completo de categorías gastronómicas disponibles (útil para obtener los IDs válidos al dar de alta un cocinero).
  - `GET /api/v1/categorias-cocinero/{id}`: Detalle de una categoría según su ID único.
  - `POST /api/v1/categorias-cocinero`: Alta de una nueva categoría validando unicidad de nombre. Ejemplo de payload: `{"nombre": "Chef Ejecutivo"}`.
  - `PUT /api/v1/categorias-cocinero/{id}`: Modificación del nombre de una categoría existente.
  - `DELETE /api/v1/categorias-cocinero/{id}`: Eliminación física de una categoría. Si tiene cocineros asociados, rechaza la operación con `400 Bad Request` y un mensaje controlado.

**Pull Request:** [#37 - API REST de Categorías de Cocinero](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/37)

#### Consulta unificada de Personal (Cocineros y Cajeros)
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

**Pull Request:** [#38 - Consulta unificada y filtros para Personal](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/38)



---

### Martin Julian Lucarelli

**Funcionalidad:** Consulta, alta, activación, desactivación y eliminación de festivales mediante API REST.

**Controlador:** `FestivalRestController`

#### Gestión y consulta de Festivales

Los endpoints de festivales utilizan la ruta base `/api/v1/festivales`. Las respuestas de consulta incluyen datos del festival, costos configurados y unidades asociadas.

##### Listar festivales

- **Endpoint GET:** `GET /api/v1/festivales`
- **Descripción:** Permite consultar festivales combinando tres filtros opcionales:
  - `onlyActive` (*Boolean*): `true` devuelve solo festivales activos; `false` devuelve activos e inactivos. Si se omite, toma `false`.
  - `fechaDesde` (*LocalDate*): incluye festivales que finalizan desde esta fecha en adelante, formato `YYYY-MM-DD`.
  - `fechaHasta` (*LocalDate*): incluye festivales que comienzan hasta esta fecha, formato `YYYY-MM-DD`.
- Las fechas se evalúan como un rango inclusivo y devuelven los festivales cuyo período se solapa con ese rango.
- **Ejemplo de consulta:** `GET /api/v1/festivales?onlyActive=true&fechaDesde=2026-12-01&fechaHasta=2026-12-31`
- **Respuesta exitosa:** `200 OK`, con una lista de festivales. Si no hay resultados, devuelve una lista vacía (`[]`).
- `400 Bad Request`: mensaje `fechaDesde no puede ser mayor que fechaHasta` si `fechaDesde` es posterior a `fechaHasta`.

##### Consultar festival por ID

- **Endpoint GET:** `GET /api/v1/festivales/{id}`
- **Descripción:** Devuelve el detalle de un festival, incluidos sus costos y unidades asociadas.
- **Respuestas HTTP:**
  - `200 OK`: festival encontrado.
  - `404 Not Found`: no existe un festival con ese ID.

##### Crear festival

- **Endpoint POST:** `POST /api/v1/festivales`
- **Descripción:** Crea un festival; el ID se genera automáticamente y no debe enviarse. Se pueden informar costos y unidades; para crear sin unidades, enviar `"idUnidades": []`.
- Valida que el nombre, la temporada y las fechas estén informados, y que la fecha de fin no sea anterior a la de inicio.
- **Respuesta exitosa:** `201 Created`, con el festival creado.

**Ejemplo de Payload (Request Body JSON):**

```json
{
  "nombre": "Festival de Verano",
  "temporada": "2026",
  "fechaInicio": "2026-12-20",
  "fechaFin": "2026-12-31",
  "activo": true,
  "costos": [
    {
      "tipoCosto": "POR_SUPERFICIE",
      "tipoUnidadAplicable": "TODAS",
      "monto": 1500.00,
      "aplicar": true
    }
  ],
  "idUnidades": []
}
```

**Respuestas HTTP:**

- `400 Bad Request`: datos inválidos o alguna unidad indicada no existe.
- `409 Conflict`: conflicto de integridad en la base de datos.

##### Desactivar festival

- **Endpoint PATCH:** `PATCH /api/v1/festivales/{id}/baja`
- **Descripción:** Marca como inactivo un festival activo. No requiere Request Body.
- **Respuestas HTTP:**
  - `200 OK`: cuerpo `"Festival desactivado correctamente"`.
  - `400 Bad Request`: el festival ya se encontraba inactivo.
  - `404 Not Found`: no existe un festival con ese ID.

##### Activar festival

- **Endpoint PATCH:** `PATCH /api/v1/festivales/{id}/alta`
- **Descripción:** Marca como activo un festival inactivo. No requiere Request Body.
- **Respuestas HTTP:**
  - `200 OK`: cuerpo `"Festival activado correctamente"`.
  - `400 Bad Request`: el festival ya se encontraba activo.
  - `404 Not Found`: no existe un festival con ese ID.

##### Eliminación física de festival

- **Endpoint DELETE:** `DELETE /api/v1/festivales/{id}`
- **Descripción:** Elimina físicamente el festival y sus costos, y quita las asociaciones con unidades. No se permite eliminar festivales que tengan pedidos asociados, para conservar el historial.
- **Respuestas HTTP:**
  - `200 OK`: cuerpo `"Festival eliminado correctamente"`.
  - `404 Not Found`: no existe un festival con ese ID.
  - `409 Conflict`: el festival tiene pedidos asociados.

**Pull Requests:**

- [#42 - feat(festival): endpoints festivales](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/42)
- [#44 - feat(Festival): Eliminar festival y activar festival](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/44)

---

### Ulises Matias Izquierdo

**Funcionalidades:** Registro y consulta de pedidos, gestión y consulta de platos mediante API REST.

**Controladores:**
- `PedidoRestController`
- `PlatoRestController`

#### Gestión y consulta de Pedidos

##### Registrar pedido

- **Endpoint POST:** `POST /api/v1/pedidos`
- **Descripción:** Permite registrar un pedido indicando el usuario del empleado, el festival, la unidad de venta y los platos solicitados.
- Reutiliza las validaciones de `PedidoService` del Hito 2.
- Verifica que el usuario indicado exista y tenga el rol `EMPLEADO`.
- Comprueba que el empleado esté asignado a la unidad de venta seleccionada.
- Verifica que el festival exista, esté activo y que la unidad participe en él.
- Comprueba que los platos existan, estén activos y pertenezcan a la unidad.
- Valida que las cantidades sean positivas y que la caja de la unidad no esté cerrada.
- Utiliza `@Valid` para comprobar los datos obligatorios.
- Conserva los precios y costos correspondientes al momento de registrar el pedido.
- **Respuesta exitosa:** `201 Created`.

**Ejemplo de Payload (Request Body JSON):**

```json
{
  "username": "USUARIO_EMPLEADO",
  "idFestival": 2,
  "idUnidad": 6,
  "detalles": [
    {
      "idPlato": 11,
      "cantidad": 2
    },
    {
      "idPlato": 12,
      "cantidad": 3
    }
  ]
}
```

*El usuario, festival, unidad y platos deben corresponder a registros válidos de la base de datos.*

##### Validación de roles y manejo de errores

Se incorporó una validación adicional en `PedidoRestController` para comprobar el rol del usuario antes de registrar un pedido, sin modificar la lógica existente de `PedidoService`.

- Los usuarios con rol `EMPLEADO` pueden registrar pedidos si cumplen las reglas de negocio.
- Los usuarios con rol `ADMINISTRADOR` o `RESPONSABLE` son rechazados.
- Si el usuario indicado no existe, se devuelve un error específico.
- Se implementaron excepciones personalizadas y manejadores locales con `@ExceptionHandler` para generar mensajes explicativos en JSON.

**Respuestas HTTP:**

- `201 Created`: pedido registrado correctamente.
- `400 Bad Request`: usuario inexistente, datos inválidos o incumplimiento de reglas de negocio.
- `403 Forbidden`: el usuario indicado no tiene rol `EMPLEADO`.
- `409 Conflict`: conflicto de integridad en la base de datos.
- `500 Internal Server Error`: error interno del servidor.

**Ejemplo de respuesta para usuario sin rol EMPLEADO:**

```json
{
  "status": 403,
  "error": "Forbidden",
  "mensaje": "El usuario no tiene permisos para registrar pedidos. Esta operación es exclusiva de empleados.",
  "path": "/api/v1/pedidos"
}
```

**Ejemplo de respuesta para usuario inexistente:**

```json
{
  "status": 400,
  "error": "Bad Request",
  "mensaje": "El usuario indicado no existe.",
  "path": "/api/v1/pedidos"
}
```

**Pull Request:** [#48 - Validaciones de roles y respuestas de error en Pedido](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/48)

##### Consultar pedidos con filtros

- **Endpoint GET:** `GET /api/v1/pedidos`
- **Descripción:** Permite consultar pedidos utilizando cinco filtros opcionales y combinables.

**Parámetros disponibles:**

- `idPedido` (Long): ID del pedido.
- `idFestival` (Long): ID del festival.
- `idUnidad` (Long): ID de la unidad de venta.
- `desde` (LocalDate): fecha inicial.
- `hasta` (LocalDate): fecha final.

**Ejemplo de consulta:**

`GET /api/v1/pedidos?idPedido=204&idFestival=2&idUnidad=6`

**Respuestas HTTP:**

- `200 OK`: consulta realizada correctamente.
- `400 Bad Request`: parámetros inválidos, como un rango de fechas incorrecto.
- `404 Not Found`: no se encontraron coincidencias para el ID de pedido indicado.

Cuando se utilizan filtros generales sin indicar `idPedido`, una consulta sin coincidencias devuelve `200 OK` con una lista vacía (`[]`).

**Pull Request:** [#40 - API REST de Pedidos](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/40)

##### Consultar pedidos por plato

- **Endpoint GET:** `GET /api/v1/pedidos/por-plato`
- **Descripción:** Permite consultar los pedidos que contienen un plato determinado, con filtros adicionales por festival y unidad de venta.

**Parámetros disponibles:**

- `idPlato` (Long): ID del plato, obligatorio.
- `idFestival` (Long): ID del festival, opcional.
- `idUnidad` (Long): ID de la unidad de venta, opcional.

**Ejemplo de consulta:**

`GET /api/v1/pedidos/por-plato?idPlato=11&idFestival=2&idUnidad=6`

**Respuestas HTTP:**

- `200 OK`: consulta realizada correctamente.
- `400 Bad Request`: identificadores inválidos.
- `404 Not Found`: no se encontraron pedidos que coincidan con el plato y los filtros indicados.

**Pull Request:** [#41 - Consulta de pedidos por plato](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/41)

##### Pruebas realizadas en Pedido

Se realizaron pruebas funcionales desde Swagger para verificar:

- Registro correcto de pedidos con uno o varios platos.
- Cálculo de subtotales y total del pedido.
- Validación de usuarios según su rol.
- Rechazo de usuarios inexistentes.
- Validación de pertenencia del empleado a la unidad de venta.
- Verificación de festivales activos y unidades participantes.
- Rechazo de platos inexistentes, inactivos o pertenecientes a otra unidad.
- Validación de cantidades positivas.
- Bloqueo del registro de pedidos cuando la caja está cerrada.
- Consultas con filtros individuales y combinados.
- Manejo de respuestas HTTP `200`, `201`, `400`, `403` y `404`.
- Comprobación de que los intentos rechazados no generan pedidos adicionales en la base de datos.

---

#### Gestión y consulta de Platos

**Funcionalidad:** Administración y consulta de platos mediante API REST, incluyendo altas, modificaciones, bajas lógicas, reactivaciones y eliminación física.

**Controlador:** `PlatoRestController`

##### Registrar plato

- **Endpoint POST:** `POST /api/v1/platos`
- **Descripción:** Registra un nuevo plato asociado a una unidad de venta.
- Valida el nombre, precio de venta, costo de producción y unidad.
- El plato se registra inicialmente con estado activo.
- **Respuesta exitosa:** `201 Created`.

**Ejemplo de Payload (Request Body JSON):**

```json
{
  "nombre": "Pizza muzzarella",
  "precioVenta": 12000.00,
  "costoProduccion": 6500.00,
  "idUnidad": 6
}
```

##### Consultar platos con filtros

- **Endpoint GET:** `GET /api/v1/platos`
- **Descripción:** Permite consultar platos mediante cinco filtros opcionales y combinables.

**Parámetros disponibles:**

- `idPlato` (Long): ID del plato.
- `nombre` (String): nombre o parte del nombre del plato.
- `idUnidad` (Long): ID de la unidad de venta.
- `activo` (Boolean): estado del plato.
- `precioMaximo` (Double): precio máximo de venta.

**Ejemplo de consulta:**

`GET /api/v1/platos?nombre=Pizza&idUnidad=6&activo=true`

**Respuestas HTTP:**

- `200 OK`: consulta realizada correctamente.
- `400 Bad Request`: parámetros inválidos.
- `404 Not Found`: no se encontraron coincidencias para el ID indicado.

##### Consultar rentabilidad de platos

- **Endpoint GET:** `GET /api/v1/platos/rentabilidad`
- **Descripción:** Devuelve el reporte de rentabilidad de platos, ordenado por ganancia histórica. Si no se indican filtros, incluye todas las unidades.
- **Parámetros opcionales:**
  - `desde` (*LocalDate*): fecha inicial inclusiva del período, formato `YYYY-MM-DD`.
  - `hasta` (*LocalDate*): fecha final inclusiva del período, formato `YYYY-MM-DD`.
  - `idUnidad` (*Long*): limita el reporte a una unidad de venta.
- La rentabilidad por unidad y el margen porcentual utilizan el precio y costo actuales del plato. Las cantidades, la facturación y la rentabilidad total usan los valores históricos guardados en cada pedido.
- La respuesta contiene, entre otros datos, `cantidadVendida`, `facturacionTotal`, `rentabilidadTotal`, `rentabilidadUnitaria` y `margenPorcentaje`.
- **Ejemplo de consulta:** `GET /api/v1/platos/rentabilidad?desde=2026-11-01&hasta=2026-11-30&idUnidad=6`
- **Respuestas HTTP:**
  - `200 OK`: reporte obtenido correctamente; devuelve una lista vacía si no hay platos para la unidad consultada.
  - `400 Bad Request`: el rango de fechas es inválido o el ID de unidad no es positivo.

#### Consultar ranking de ventas de platos

- **Endpoint GET:** `GET /api/v1/platos/ranking-ventas`
- **Descripción:** Devuelve los platos ordenados por cantidad vendida, usando los precios históricos guardados en los detalles de pedido para calcular la facturación.
- **Parámetros opcionales:**
  - `desde` (*LocalDate*): fecha inicial inclusiva del período, formato `YYYY-MM-DD`.
  - `hasta` (*LocalDate*): fecha final inclusiva del período, formato `YYYY-MM-DD`.
  - `idUnidad` (*Long*): limita el ranking a una unidad de venta.
- **Ejemplo de consulta:** `GET /api/v1/platos/ranking-ventas?desde=2026-12-01&hasta=2026-12-31&idUnidad=6`
- **Respuestas HTTP:**
  - `200 OK`: ranking obtenido correctamente; devuelve una lista vacía si no hay ventas en el período.
  - `400 Bad Request`: `desde no puede ser mayor que hasta` o el ID de unidad no es positivo.

##### Actualizar plato

- **Endpoint PUT:** `PUT /api/v1/platos/{id}`
- **Descripción:** Permite modificar nombre, precio de venta, costo de producción y unidad de venta.
- Conserva el estado activo o inactivo del plato.
- Valida posibles incompatibilidades al cambiar la unidad de venta cuando existen pedidos históricos.
- **Respuesta exitosa:** `200 OK`.
- **Conflicto:** `409 Conflict` cuando el cambio es incompatible con los pedidos históricos.

##### Baja lógica de plato

- **Endpoint PATCH:** `PATCH /api/v1/platos/{id}/desactivar`
- **Descripción:** Desactiva un plato utilizando únicamente su ID.
- Establece el atributo `activo` en `false`.
- No elimina el registro de la base de datos ni altera sus pedidos históricos.
- No requiere Request Body.
- **Respuesta exitosa:** `200 OK`.

##### Reactivación de plato

- **Endpoint PATCH:** `PATCH /api/v1/platos/{id}/activar`
- **Descripción:** Reactiva un plato utilizando únicamente su ID.
- Establece el atributo `activo` en `true`.
- No requiere Request Body.
- **Respuesta exitosa:** `200 OK`.

##### Eliminación física de plato

- **Endpoint DELETE:** `DELETE /api/v1/platos/{id}`
- **Descripción:** Elimina físicamente un plato únicamente cuando no tiene detalles de pedidos asociados.
- Si existen pedidos históricos relacionados, se impide su eliminación para conservar la integridad de la información.
- **Respuesta exitosa:** `204 No Content`.
- **Conflicto:** `409 Conflict` si el plato tiene pedidos históricos.

##### Pruebas y validaciones de Plato

Se incorporaron pruebas automatizadas relacionadas con la rentabilidad de platos:

- `PlatoRentabilidadRestControllerTest`
- `PlatoRentabilidadServiceTest`

Los endpoints están documentados mediante Swagger, incluyendo parámetros, ejemplos de respuestas y códigos HTTP.

**Pull Request:** [#45 - API REST de Plato y pruebas de rentabilidad](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/45)

---

### Valentín Noel Hurtado

**Funcionalidad:** Registro, consulta, modificación, inscripción a festivales y baja de unidades de venta (Food Trucks y Puestos Desmontables) mediante API REST.

**Controlador:** `UnidadVentaRestController`

#### Gestión y consulta de Unidades de Venta

Todos los endpoints responden con un DTO propio (`UnidadVentaRespuesta`) que incluye los datos comunes de la unidad, los datos propios de cada tipo (en `null` cuando no corresponden) y la lista de festivales en los que participa.

**Ejemplo de respuesta:**

```json
{
  "idUnidad": 4,
  "codigoUnico": "PD00000001",
  "nombreComercial": "Empanadas La Abuela",
  "tipo": "Puesto desmontable",
  "superficieM2": 20,
  "patente": null,
  "electricidad": null,
  "cantidadCarpas": 3,
  "tiempoMontajeMinutos": 60,
  "festivales": [
    {
      "idFestival": 1,
      "nombre": "Festival de Invierno 2026"
    }
  ]
}
```

##### Registrar unidad de venta

- **Endpoint POST:** `POST /api/v1/unidades-venta`
- **Descripción:** Registra un Food Truck o un Puesto Desmontable junto con su usuario responsable y lo inscribe en un festival.
- Reutiliza `registrarUnidad(...)` de `UnidadVentaService` del Hito 2, sin modificarlo.
- Verifica que el festival exista, esté activo y no haya finalizado.
- Valida los datos propios del tipo elegido: patente y electricidad para un Food Truck; cantidad de carpas y tiempo de montaje (mínimo 1) para un Puesto Desmontable.
- Genera automáticamente el código único de la unidad (`FT` o `PD` + 8 dígitos).
- Crea la cuenta del responsable con rol `RESPONSABLE` y le envía por correo un código de verificación.
- Utiliza `@Valid` sobre `RegistroUnidadVentaDTO` para comprobar los datos obligatorios.
- Los ejemplos de Swagger traen valores para `COMPLETAR`: si se envían sin modificar, la API responde `400` y no registra nada por error.
- **Respuesta exitosa:** `201 Created`, con la unidad creada (incluye el id y el código generado).

**Ejemplo de Payload (Request Body JSON):**

```json
{
  "tipoUnidad": "FOOD_TRUCK",
  "nombreComercial": "Burgers del Sur",
  "superficieM2": 14.5,
  "patente": "AE123FG",
  "electricidad": true,
  "emailResponsable": "responsable@test.com",
  "contrasenaResponsable": "123456",
  "idFestival": 2
}
```

*Para un Puesto Desmontable se usa `"tipoUnidad": "PUESTO_DESMONTABLE"` y se reemplazan `patente` y `electricidad` por `cantidadCarpas` y `tiempoMontajeMinutos`.*

**Respuestas HTTP:**

- `201 Created`: unidad registrada correctamente.
- `400 Bad Request`: datos inválidos, festival inexistente, inactivo o finalizado, email ya registrado o faltan los datos del tipo elegido.

**Pull Request:** [#47 - POST para registrar unidades de venta](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/47)

##### Consultar unidades de venta con filtros (Requisito Hito 3)

- **Endpoint GET:** `GET /api/v1/unidades-venta/filtrar`
- **Descripción:** Permite consultar unidades de venta mediante cinco filtros opcionales y combinables. Si no se envía ningún filtro, devuelve todas las unidades.
- Reutiliza `listarUnidades()` y `listarPorFestival(...)` de `UnidadVentaService` y aplica el resto de los filtros sobre ese resultado.
- Los resultados se ordenan por nombre comercial.

**Parámetros disponibles:**

- `idFestival` (Long): ID del festival en el que participa la unidad.
- `tipo` (String): tipo de unidad (`FOOD_TRUCK` o `PUESTO_DESMONTABLE`).
- `superficieMinima` (Float): superficie mínima en m², incluida.
- `electricidad` (Boolean): solo Food Trucks; `true` para unidades con electricidad, `false` para unidades sin electricidad.
- `cantidadCarpasMinima` (Integer): solo Puestos Desmontables; cantidad mínima de carpas, incluida.

*Los filtros `electricidad` y `cantidadCarpasMinima` corresponden a un solo tipo de unidad: al usarlos, las unidades del otro tipo quedan excluidas.*

**Ejemplo de consulta:**

`GET /api/v1/unidades-venta/filtrar?idFestival=1&tipo=PUESTO_DESMONTABLE&cantidadCarpasMinima=2`

**Respuestas HTTP:**

- `200 OK`: consulta realizada correctamente. Una consulta sin coincidencias devuelve una lista vacía (`[]`).
- `400 Bad Request`: tipo inexistente, superficie negativa, cantidad de carpas menor a 1 o festival inexistente.

**Pull Request:** [#46 - GET de listado y filtros de unidades de venta](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/46)

##### Otros endpoints GET de Unidades de Venta

- `GET /api/v1/unidades-venta`: listado general de todas las unidades de venta, sean Food Trucks o Puestos Desmontables.
- `GET /api/v1/unidades-venta/{id}`: retorna el detalle de una unidad de venta según su ID (`404` si no existe). Su respuesta puede copiarse y pegarse en el cuerpo del `PUT` para editar solo lo necesario, ya que los campos no editables se ignoran.

##### Actualizar unidad de venta

- **Endpoint PUT:** `PUT /api/v1/unidades-venta/{id}`
- **Descripción:** Modifica los datos editables de una unidad: nombre comercial, superficie y los datos propios de su tipo.
- El tipo, el código único, el responsable y los festivales no se modifican desde este endpoint.
- Si se envían datos del otro tipo de unidad, se ignoran.
- Aplica las mismas reglas que el registro (patente y electricidad obligatorias para un Food Truck; carpas y montaje mínimos para un Puesto Desmontable).
- Utiliza `@Valid` sobre `ModificacionUnidadVentaDTO`.
- **Respuesta exitosa:** `200 OK`, con la unidad actualizada.

**Ejemplo de Payload (Request Body JSON):**

```json
{
  "nombreComercial": "Empanadas La Abuela Renovada",
  "superficieM2": 22,
  "cantidadCarpas": 4,
  "tiempoMontajeMinutos": 45
}
```

**Respuestas HTTP:**

- `200 OK`: unidad modificada correctamente.
- `400 Bad Request`: datos inválidos o faltan los datos propios del tipo de la unidad.
- `404 Not Found`: no existe una unidad de venta con el ID indicado.

##### Inscribir unidad de venta en un festival

- **Endpoint PATCH:** `PATCH /api/v1/unidades-venta/{id}/festivales/{idFestival}`
- **Descripción:** Agrega un festival a la lista de festivales de una unidad existente, sin modificar ningún otro dato.
- Verifica que el festival exista, esté activo y no haya finalizado (misma regla que el registro).
- Comprueba que la unidad no esté ya inscripta en ese festival.
- No requiere Request Body.
- **Respuesta exitosa:** `200 OK`, con la lista de festivales actualizada.

**Respuestas HTTP:**

- `200 OK`: unidad inscripta correctamente.
- `400 Bad Request`: festival inexistente, inactivo o finalizado, o la unidad ya participa de ese festival.
- `404 Not Found`: no existe una unidad de venta con el ID indicado.

##### Desinscribir unidad de venta de un festival

- **Endpoint DELETE:** `DELETE /api/v1/unidades-venta/{id}/festivales/{idFestival}`
- **Descripción:** Quita un festival de la lista de festivales de una unidad. Elimina la relación, no la unidad ni el festival.
- Comprueba que la unidad esté inscripta en ese festival.
- No se permite si el festival ya finalizó, para conservar el historial de participación.
- No se permite si la unidad tiene pedidos o liquidaciones de sueldo registrados en ese festival.
- La unidad debe seguir participando en al menos un festival; para dejar de participar en todos, se debe eliminar la unidad.
- No requiere Request Body.
- **Respuesta exitosa:** `200 OK`, con la lista de festivales actualizada.

**Respuestas HTTP:**

- `200 OK`: unidad desinscripta correctamente.
- `400 Bad Request`: festival inexistente o finalizado, la unidad no participa de ese festival, tiene pedidos o liquidaciones en él, o es su único festival.
- `404 Not Found`: no existe una unidad de venta con el ID indicado.

##### Eliminación física de unidad de venta

- **Endpoint DELETE:** `DELETE /api/v1/unidades-venta/{id}`
- **Descripción:** Elimina físicamente una unidad de venta de la base de datos.
- Sus inscripciones a festivales se eliminan y sus empleados quedan disponibles para otra unidad.
- Si la unidad tiene pedidos, platos, cierres de caja o liquidaciones registradas, se impide su eliminación para conservar la integridad de la información.
- La cuenta del usuario responsable no se elimina.
- **Respuesta exitosa:** `204 No Content`.

**Respuestas HTTP:**

- `204 No Content`: unidad eliminada correctamente.
- `404 Not Found`: no existe una unidad de venta con el ID indicado.
- `409 Conflict`: la unidad tiene pedidos, platos, cierres de caja o liquidaciones registradas.

**Pull Request:** [#49 - GET por id, PUT, PATCH y DELETE de unidades de venta](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/49)

##### Pruebas realizadas en Unidad de Venta

Se realizaron pruebas funcionales desde Swagger para verificar:

- Listado de unidades con los datos propios de cada tipo y sus festivales.
- Consultas con filtros individuales y combinados (festival, tipo, superficie, electricidad y carpas), incluyendo los valores límite incluidos.
- Rechazo de parámetros inválidos (tipo inexistente, valores negativos y festival inexistente).
- Registro de Food Trucks y Puestos Desmontables con generación del código único.
- Rechazo de registros con email repetido, festival inactivo, datos faltantes del tipo o valores de ejemplo sin completar.
- Modificación de datos editables, conservando el código, el tipo y los festivales.
- Inscripción de una unidad en un segundo festival y rechazo de inscripciones duplicadas o en festivales inactivos.
- Desinscripción de festivales y rechazo cuando el festival finalizó, la unidad tiene pedidos o es su único festival.
- Eliminación de una unidad sin referencias (`204`) y rechazo de unidades con pedidos o platos (`409`).
- Manejo de respuestas HTTP `200`, `201`, `204`, `400`, `404` y `409`.

---

## Pull Requests de las funcionalidades desarrolladas

| PR | Descripción |
|----|-------------|
| [#40](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/40) | Implementación de API REST de Pedido y consulta con cinco filtros. |
| [#41](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/41) | Consulta de pedidos por plato con filtros adicionales. |
| [#42](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/42) | GET para listar con estado y rango de fechas, consultar festivales por ID, POST para dar de alta y PATCH para desactivar. |
| [#44](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/44) | PATCH para activar y DELETE para eliminar físicamente un festival. |
| [#45](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/45) | API REST de Plato y pruebas automatizadas de rentabilidad. |
| [#46](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/46) | `UnidadVentaRestController` con GET de listado y GET con cinco filtros combinables. |
| [#47](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/47) | POST para registrar unidades de venta. |
| [#48](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/48) | Validaciones de roles y mejoras en las respuestas de error de Pedido. |
| [#49](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/49) | GET por id, PUT, PATCH y DELETE para modificar, inscribir/desinscribir en festivales y eliminar unidades de venta. |
| [#51](https://github.com/uli1s3s/TPGrupalOO2Hito2Grupo02/pull/51) | GET de festivales con los filtros `onlyActive`, `fechaDesde` y `fechaHasta`. |
