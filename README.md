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

Se requiere Android Studio, SDK Android 37 y un JDK compatible con Gradle. La validación Android registrada el 4 de diciembre utilizó JDK 25; el backend declara por separado toolchain Java 21. El SDK de compilación no obliga a usar un emulador Android 37: la app tiene minSdk 24 y el ensayo de login reciente utilizó Android 15. Abra **Android/** como proyecto, copie `Android/.env.example` a `Android/.env` solo si necesita sobrescribir valores públicos y configure `API_BASE_URL` con barra final. Los valores Cognito de issuer, client ID, callback y logout deben coincidir con el App Client autorizado; no incluya tokens, claves ni contraseñas en el archivo.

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
[`docs_2/VIEWS_AND_BACKLOG.md`](docs_2/VIEWS_AND_BACKLOG.md).
El equipo proporcionó el [prototipo Android en Figma Make](https://www.figma.com/make/XRSBaaciz04hOXFUU4plPC/mockup-app).
Dentro de ese único enlace se seleccionan las vistas a comparar con las capturas
de la matriz; no se necesitan enlaces individuales por pantalla. La matriz distingue
implementación, evidencia pendiente y backlog futuro. El acceso del evaluador y la
comparación visual se comprueban por separado.

## Límites relevantes

La caché y las operaciones locales no reemplazan la confirmación del backend. La asistencia pendiente no es asistencia confirmada. La recepción Android no aplica la excepción web sin GPS: conserva la política geográfica del backend. PostgreSQL pertenece al backend; Room/SQLite solo existe en el dispositivo.
