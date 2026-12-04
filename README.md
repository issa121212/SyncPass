# SyncPass Android

Cliente Android de SyncPass para gestionar proyectos comunitarios, eventos, inscripciones, asistencia mediante QR y encuestas. Es un MVP académico basado en el caso conservado en [docs_2/caso.md](docs_2/caso.md). Comparte API con la aplicación web; el código del backend revisado está en [Backend/](Backend/).

## Funcionalidades principales

- Inicio y cierre de sesión mediante Amazon Cognito.
- Vistas y acciones según rol: docencia, recepción/voluntariado, participante y administración.
- Gestión remota de proyectos y eventos; gestión local de recintos.
- Inscripción, credencial QR, recepción autorizada y encuesta posterior a presencia.
- Caché Room, cola de operaciones y creación offline de proyectos/eventos con UUID.
- Validación de ubicación para recepción Android cuando el evento tiene zona.

## Requisitos y ejecución

Se requiere Android Studio, SDK Android 37 y un JDK compatible con Gradle (las comprobaciones documentadas usan JDK 21). Abra **Android/** como proyecto, copie `Android/.env.example` a `Android/.env` solo si necesita sobrescribir valores públicos y configure `API_BASE_URL` con barra final. Los valores Cognito de issuer, client ID, callback y logout deben coincidir con el App Client autorizado; no incluya tokens, claves ni contraseñas en el archivo.

Abra `Android/`, espere Gradle Sync, seleccione la configuración Android `SyncPass` (o `app`) y un dispositivo, y ejecute Run. La app usa la `API_BASE_URL` configurada; el backend se inicia por sus propios comandos. Para validación local: `./gradlew.bat :app:check` dentro de `Android/`.

## Documentación

- [Alcance y requisitos](docs/01_SCOPE_AND_REQUIREMENTS.md)
- [Reglas de negocio](docs/02_BUSINESS_RULES.md)
- [Casos de uso y flujos](docs/03_USE_CASES_AND_FLOWS.md)
- [Arquitectura](docs/ARCHITECTURE.md)
- [Flujo de datos](docs/DATA_FLOW.md)
- [Persistencia](docs/DATABASE.md)
- [API](docs/API_ENDPOINTS.md)
- [Sistema visual](docs/DESIGN_SYSTEM.md)
- [Índice complementario](docs_2/README.md)

La trazabilidad de pantallas y Figma se mantiene en
[`docs_2/32-VALIDACION-FINAL-ANDROID.md`](docs_2/32-VALIDACION-FINAL-ANDROID.md).
El equipo proporcionó el [prototipo Android en Figma Make](https://www.figma.com/make/XRSBaaciz04hOXFUU4plPC/mockup-app).
Su acceso para el evaluador y la correspondencia de pantallas están pendientes
de comprobación. Las capturas existentes se conservan como referencias reales.

## Límites relevantes

La caché y las operaciones locales no reemplazan la confirmación del backend. La asistencia pendiente no es asistencia confirmada. La recepción Android no aplica la excepción web sin GPS: conserva la política geográfica del backend. PostgreSQL pertenece al backend; Room/SQLite solo existe en el dispositivo.
