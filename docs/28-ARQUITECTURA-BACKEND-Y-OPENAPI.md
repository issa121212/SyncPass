# Arquitectura del backend y contrato OpenAPI

Actualización de pruebas: la medición posterior con PostgreSQL desechable y JaCoCo está en [Pruebas y cobertura del backend](29-PRUEBAS-Y-COBERTURA-BACKEND.md). Los resultados con cinco omitidas de este documento corresponden a la revisión anterior; la nueva ejecución completa registra 71 aprobadas y ninguna omitida.

## Objetivo y alcance

Separar responsabilidades del backend compartido sin alterar rutas, JSON, permisos o datos existentes. El cambio se desarrolla desde develop en `refactor/backend-capas-openapi` y se propone mediante pull request. No modifica Android, el frontend web, EC2 ni el esquema de la base de datos.

## Flujo de una solicitud

El cliente llama a la API. La infraestructura de despliegue dirige la solicitud al proceso Spring Boot; Spring Security comprueba el JWT. El controller recibe el Request y aplica validacion y permisos declarativos. El service ejecuta el caso de uso, comprueba reglas y propiedad del recurso dentro de una transaccion. Los repositories consultan o guardan entidades JPA. Los mappers convierten los datos obtenidos a Response y el controller entrega la respuesta HTTP. GlobalExceptionHandler traduce errores de negocio y de infraestructura al formato de error de la API.

La capa de servicios contiene reglas y no construye respuestas HTTP. BusinessException transporta una categoria de negocio y un mensaje. El manejador global asigna 400, 401, 403, 404, 409 o 422 segun la categoria. Se mantienen los mensajes y estados anteriores para no romper a los consumidores.

## Separacion de eventos

| Archivo | Responsabilidad |
| --- | --- |
| EventoController.java | Entrada HTTP de los recursos de eventos; delegacion y permisos por operacion. |
| EventoService.java | Listar, obtener, crear, editar, eliminar y consultar QR del evento. |
| InscripcionService.java | Inscripcion, disponibilidad de cupos y registro inicial de asistencia no presente. |
| AsistenciaService.java | Recepcion QR, autorizacion del receptor, geocerca e idempotencia de asistencia. |
| EventoConsultaService.java | Componer detalle, contadores, indicadores del usuario y lista de asistentes. |
| EncuestaService.java | Guardar y consultar encuestas con sus reglas. |
| SyncService.java | Coordinar operaciones de sincronizacion reutilizando casos de uso. |
| EventoMapper.java | Construir EventoResponse con datos y contadores ya obtenidos. |
| AsistenciaMapper.java | Construir AsistenciaResponse sin consultas. |
| ProyectoMapper.java | Construir ProyectoResponse sin consultas. |
| EncuestaMapper.java | Construir EncuestaResponse sin consultas. |

Los paquetes controller, dto, service, domain, mapper, repository, model, security, integration, exception y config tienen las responsabilidades descritas en Backend/README.md. La composicion de consultas esta separada del mapeo puro. Los controllers no consultan directamente repositories. Los services siguen utilizando Spring y entidades JPA; se documenta un monolito por capas, no una separacion hexagonal estricta.

## Comportamiento preservado

- Inscripcion y presencia siguen siendo estados distintos.
- Eliminar eventos con historial sigue bloqueado; cancelar conserva el historial.
- Las escrituras mantienen transacciones, control de cupos y reintentos idempotentes.
- La autorizacion depende del JWT y del responsable; ocultar un boton no es autorizacion.
- La excepcion web por cliente OAuth autorizado se conserva. Android sigue sujeto a la politica geografica configurada; no se cambia ENFORCE a AUDIT.
- No se agregan migraciones Flyway, no se renombran tablas y no se borran datos.

## OpenAPI y Swagger UI

Se integra springdoc-openapi-starter-webmvc-ui. OpenApiConfig define informacion de la API, servidor relativo, esquema Bearer JWT y respuestas de error. Los contratos se derivan del codigo para evitar una especificacion manual desconectada. Los controllers agrupan operaciones con etiquetas.

`/swagger-ui/index.html` presenta el explorador; `/v3/api-docs` entrega OpenAPI JSON. En local son accesibles sin login para consultar el contrato; las operaciones privadas requieren access token. En los demas perfiles la documentacion esta protegida por defecto y puede habilitarse explicitamente con OPENAPI_PUBLIC=true. Esta bandera solo abre las rutas documentales.

La ruta heredada PUT /api/eventos/{id}/asistencias/me figura como deshabilitada y obsoleta; no se presenta como una alternativa para autorreportar presencia. La interfaz permite ejecutar operaciones reales al proporcionar un token: el contrato no es un servidor simulado.

## Validacion

Se ejecutan las pruebas existentes despues de extraer los servicios y se adaptan a BusinessException. Se agregan comprobaciones sobre conversion de identidad, fecha, contadores, coordenadas y estados; traduccion de categorias a estados HTTP; esquema OpenAPI, Swagger UI y seguridad con documentacion publica o protegida.

El reporte actual queda en Backend/build/reports/tests/test/index.html. Resultado de esta rama: 62 pruebas descubiertas, 57 aprobadas, 0 fallidas y 5 omitidas. El comando `gradlew -p Backend test bootJar --console=plain` termino con BUILD SUCCESSFUL. Las omitidas pertenecen a PostgresAttendanceIntegrationTest (1), PostgresCrudIntegrationTest (3) y PostgresIdentityIntegrationTest (1), por falta de TEST_POSTGRES_URL o Docker. Se conservan avisos de APIs obsoletas de Gradle y de una prueba existente; no impidieron compilar ni empaquetar. Las pruebas PostgreSQL requieren su entorno; las omitidas se informan por separado. No se demuestra despliegue ni se modifica EC2 en este trabajo.
