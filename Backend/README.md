# SyncPass API

Backend compartido por Android y SyncPassWeb. Monolito Spring Boot organizado en capas; Java, Spring Security, Spring Data JPA y PostgreSQL en produccion. El codigo oficial del backend de este repositorio esta en esta carpeta.

## Responsabilidades

| Paquete | Responsabilidad |
| --- | --- |
| controller | Rutas HTTP, validacion de entrada y autorizacion declarativa. Delega los casos de uso. |
| dto | Contratos Request/Response y restricciones Jakarta Validation. |
| service | Casos de uso, reglas de negocio y limites transaccionales. |
| domain | Categorias de error de negocio sin dependencia de HTTP. |
| mapper | Conversion de datos a respuestas; no ejecuta consultas ni decide permisos. |
| repository | Acceso a datos con Spring Data JPA y consultas/bloqueos. |
| model | Entidades JPA, relaciones y enumeraciones persistidas. |
| security | Autenticacion JWT Cognito y traduccion de roles. |
| integration | Integracion con servicios externos como Cognito. |
| exception | Traduccion central de errores al contrato HTTP. |
| config | Configuracion de infraestructura, seguridad y OpenAPI. |

EventoService administra el catalogo y CRUD; InscripcionService procesa inscripciones; AsistenciaService controla la recepcion QR; EventoConsultaService compone consultas y proyecciones. EncuestaService conserva el caso de uso de encuestas y SyncService coordina lotes reutilizando los servicios de negocio.

Es una arquitectura por capas con inyeccion por constructor. Las entidades JPA y Spring siguen presentes en la capa de servicios: no se presenta como Clean Architecture estricta ni como microservicios.

## Ejecutar localmente

Desde la raiz del repositorio, en PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'local'
.\Backend\gradlew.bat -p Backend bootRun
```

Requiere JDK compatible con Gradle y toolchain Java 21. Revisar `.env.example` para valores de configuracion. Spring Boot no carga automaticamente un archivo `.env`: exportar las variables o usar el mecanismo de ejecucion del equipo. El perfil local usa H2 en memoria; no prueba las migraciones PostgreSQL ni conserva datos al detenerse.

## Swagger / OpenAPI

Con el perfil local activo:

- Interfaz: http://localhost:8080/swagger-ui/index.html
- Contrato JSON: http://localhost:8080/v3/api-docs

springdoc genera el contrato desde controllers, DTO y validaciones. Incluye esquemas Request/Response, errores y autenticacion Bearer JWT. En Authorize se introduce un access token vigente de Cognito. Publicar la documentacion no elimina los permisos de las operaciones.

Fuera del perfil local, la documentacion requiere autenticacion por defecto (`OPENAPI_PUBLIC=false`). Si se decide habilitar acceso anonimo al contrato y a la interfaz, configurar explicitamente `OPENAPI_PUBLIC=true`. La interfaz protegida no ofrece una pantalla de login propia: para explorar localmente usar el perfil local. No se cambiaron valores de EC2.

## Pruebas

Con Docker Desktop iniciado (motor Linux), desde la raiz del repositorio:

```powershell
.\Backend\gradlew.bat -p Backend backendCheck
```

Ejecuta las pruebas locales, la integracion con PostgreSQL desechable, el reporte combinado JaCoCo y bootJar. No necesita EC2, cuentas Cognito, TEST_POSTGRES_URL ni datos reales. Si Docker no esta disponible, la comprobacion PostgreSQL falla en lugar de omitirla silenciosamente.

Reportes HTML locales:

- `Backend/build/reports/tests/test/index.html`: pruebas locales (JUnit, mocks y H2/MockMvc).
- `Backend/build/reports/tests/postgresTest/index.html`: PostgreSQL real con Flyway/JPA.
- `Backend/build/reports/jacoco/backend/html/index.html`: cobertura combinada del codigo de main.

Solo para pruebas locales sin Docker: `gradlew.bat -p Backend test jacocoTestReport`. Su cobertura separada queda en `build/reports/jacoco/test/html/index.html`; no acredita PostgreSQL.

Resultado registrado: 84 pruebas locales y 8 PostgreSQL aprobadas, sin omisiones. Cobertura combinada: 87,70 % de lineas y 84,76 % de ramas. No se mezcla con Android ni React. Los reportes son reproducibles y la medicion no acredita servicios reales de Cognito o EC2.

Guia para ejecutar, interpretar y presentar resultados: [pruebas y cobertura del backend](../docs_2/29-PRUEBAS-Y-COBERTURA-BACKEND.md).

Detalle de la reorganizacion y limites: [arquitectura y OpenAPI](../docs_2/28-ARQUITECTURA-BACKEND-Y-OPENAPI.md).

El control `backendCoverageVerification`, incluido en `backendCheck`, exige al menos 80 % de líneas y 80 % de ramas de todo main, sin exclusiones manuales.
