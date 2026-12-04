# API consumida por Android

Fuente revisada: `Android/.../data/remote/SyncPassApi.kt` y controladores en `Backend/src/main/java/.../controller/`. Todas las rutas de negocio usan Bearer access token, salvo `GET /api/health`. Retrofit declara/adapta las llamadas; OkHttp transporta e inyecta `Authorization`; Gson convierte JSON. Decodificar JWT localmente no valida su firma: esa validación ocurre en Spring Boot con JWKS/issuer y `client_id` permitido.

## Acceso y registro

Android inicia sesión con Hosted UI Cognito, no con `POST /api/auth/login`.
El backend conserva rutas públicas de autenticación, diferentes de las rutas de
negocio protegidas:

| Ruta                                         | Comportamiento y límite                                                                                                                          |
| -------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| `POST /api/auth/registro`                    | Recibe email, password y nombre; el servicio fija `PARTICIPANTE`. Necesita configuración y permisos AWS; no permite elegir roles privilegiados.  |
| `POST /api/auth/login`                       | Login por contraseña opcional, deshabilitado por defecto mediante `app.auth.password-login-enabled`; no sustituye el flujo Hosted UI de Android. |
| `POST /api/auth/olvide-contrasena/solicitar` | Solicita el procedimiento de recuperación de Cognito; no crea una cuenta nueva.                                                                  |
| `POST /api/auth/olvide-contrasena/confirmar` | Confirma la recuperación con código y nueva contraseña conforme a las reglas de Cognito.                                                         |

Una identidad autenticada sin grupos reconocidos obtiene `PARTICIPANTE` por
defecto en el backend. La existencia de estas rutas no demuestra que el User Pool
muestre autorregistro en su interfaz. Los códigos HTTP de la API y los mensajes
del formulario Cognito pertenecen a etapas distintas; véanse los
[casos de acceso](../docs_2/35-ACCESO-COGNITO-Y-ROLES.md).

## Contratos declarados en Retrofit

Todas estas rutas están en `data/remote/SyncPassApi.kt`. La columna de uso
separa llamadas activas de contratos legacy/batch que siguen declarados.
Los DTO están en `ApiModels.kt`; no se envían modelos Room como cuerpos HTTP.

| Método y ruta                                 | Request                        | Response                       | Uso y restricción                                                       |
| --------------------------------------------- | ------------------------------ | ------------------------------ | ----------------------------------------------------------------------- |
| `GET /api/sync/capabilities`                  | `Sin body`                     | `CreationCapabilities`         | Docente/ADMIN; consulta antes de sincronizar creaciones.                |
| `GET /api/auth/me`                            | `Sin body`                     | `UsuarioResponse`              | Perfil autenticado usado por Android.                                   |
| `GET /api/usuarios/me/qr`                     | `Sin body`                     | `QrResponse`                   | QR personal de participante.                                            |
| `GET /api/proyectos`                          | `Sin body`                     | `List<ProyectoResponse>`       | Catálogo autenticado.                                                   |
| `GET /api/proyectos/{id}`                     | `id en ruta`                   | `ProyectoResponse`             | Detalle autenticado.                                                    |
| `PUT /api/proyectos/{id}`                     | `ProyectoRequest`              | `ProyectoResponse`             | Docente responsable / ADMIN; requiere red.                              |
| `DELETE /api/proyectos/{id}`                  | `id en ruta`                   | `Sin body`                     | Responsable / ADMIN; proyecto sin eventos.                              |
| `POST /api/proyectos`                         | `ProyectoRequest`              | `ProyectoResponse`             | Docente / ADMIN; creación sincronizada lleva clientUuid.                |
| `GET /api/eventos`                            | `proyectoId opcional en query` | `List<EventoResponse>`         | Catálogo autenticado.                                                   |
| `GET /api/eventos/{id}`                       | `id en ruta`                   | `EventoResponse`               | Detalle y marcas de la persona autenticada.                             |
| `POST /api/eventos`                           | `EventoRequest`                | `EventoResponse`               | Responsable del proyecto / ADMIN; UUID de creación.                     |
| `PUT /api/eventos/{id}`                       | `EventoRequest`                | `EventoResponse`               | Responsable / ADMIN; requiere confirmación remota.                      |
| `DELETE /api/eventos/{id}`                    | `id en ruta`                   | `Sin body`                     | Responsable / ADMIN; sin historial incompatible ni pendientes locales.  |
| `POST /api/eventos/inscribirse`               | `InscribirseRequest`           | `EventoResponse`               | Participante / compatibilidad ESTUDIANTE; no acredita presencia.        |
| `GET /api/eventos/{id}/asistentes`            | `id en ruta`                   | `List<AsistenteResponse>`      | Receptor autorizado.                                                    |
| `POST /api/eventos/{id}/asistencias/escanear` | `AsistenciaRequest`            | `AsistenciaResponse`           | Voluntario, docente responsable o ADMIN; QR y geocerca.                 |
| `GET /api/eventos/{id}/asistencias/me`        | `id en ruta`                   | `AsistenciaResponse`           | Consulta propia de participante / compatibilidad.                       |
| `PUT /api/eventos/{id}/asistencias/me`        | `AsistenciaRequest`            | `AsistenciaResponse declarado` | Legacy: PUT denegado por backend; la cola no lo usa para automarcación. |
| `PUT /api/eventos/{id}/encuestas/me`          | `EncuestaRequest`              | `EncuestaResponse`             | Titular participante con presencia confirmada.                          |
| `GET /api/eventos/{id}/encuestas`             | `id en ruta`                   | `List<EncuestaEventoResponse>` | Docente responsable / ADMIN.                                            |
| `POST /api/sync/asistencias`                  | `List<AsistenciaSyncItem>`     | `SyncResult`                   | Batch declarado; no lo usa la cola individual actual.                   |
| `POST /api/sync/encuestas`                    | `List<EncuestaSyncItem>`       | `SyncResult`                   | Batch declarado; no lo usa la cola individual actual.                   |

`GET /api/usuarios/me` también existe en el backend como consulta de perfil,
pero el método `me()` de este cliente usa `/api/auth/me`. `GET /api/health`
es público y no forma parte de esos 22 métodos de negocio del interfaz Retrofit.
No se publica un endpoint remoto de recintos: su CRUD es Room local.

## Configuración HTTP y autenticación

`AppConfig` expone la base compilada en `BuildConfig.API_BASE_URL`, con barra final.
Gradle lee `.env` o, si no existe, `.env.example`; para valores ausentes consulta
variables del sistema y los fallback del build. No se mezclan ambos archivos como
si `.env.example` completara automáticamente cada clave de `.env`.

`ApiClient` crea Retrofit con Gson y un OkHttpClient con timeout de conexión 20 s
y lectura 30 s. `AccountAuthorizationInterceptor` obtiene un snapshot de access
token para la cuenta ligada al cliente y añade `Authorization: Bearer ...`.
No se agrega esa cabecera en cada anotación Retrofit ni se usan credenciales de
usuario en los DTO de negocio. Debug usa logging BASIC y release NONE; no debe
habilitarse logging de cuerpos/cabeceras para publicar tokens.

Los objetos JSON de perfil y recursos corresponden a los DTO de SyncPass. No se
inventa un envoltorio `item` de otra API. Un access token decodificable no demuestra
firma válida: Spring comprueba JWT, issuer, expiración, `token_use=access` y cliente.

## Campos y reglas de los cuerpos

| DTO                    | Campos relevantes                                                                                                             |
| ---------------------- | ----------------------------------------------------------------------------------------------------------------------------- |
| `ProyectoRequest`      | nombre; descripción, área, unidad y fechas opcionales; estado; `clientUuid` para la creación idempotente.                     |
| `EventoRequest`        | proyectoId, nombre, fechaHora ISO, cupos; recinto/dirección; coordenadas juntas o ausentes; radio, estado y UUID de creación. |
| `InscribirseRequest`   | `codigoQr` del evento.                                                                                                        |
| `AsistenciaRequest`    | QR de participante, marcadoEn, clientUuid; para zona Android: latitud, longitud, precisionMetros y ubicacionEn.               |
| `EncuestaRequest`      | satisfacción y utilidad 1–5; comentario y fecha de envío opcionales.                                                          |
| `CreationCapabilities` | `creacionIdempotente`, que el sincronizador comprueba antes de enviar creaciones.                                             |

Aunque un campo geográfico sea nullable en el DTO, el backend puede exigirlo
para un evento Android con zona. Nullable no significa permitido en cualquier
contexto. Los POST normales de proyecto/evento reciben el UUID de su creación:
no existe un endpoint inventado `/sync/crearEvento` para ese proceso.

### Ejemplo ficticio de creación de evento

```json
{
  "proyectoId": 42,
  "nombre": "Taller de demostración",
  "fechaHora": "2026-12-10T18:00:00",
  "cupos": 30,
  "radioMetros": 200,
  "estado": "PROGRAMADO",
  "clientUuid": "00000000-0000-4000-8000-000000000001"
}
```

Es una representación de contrato, no una solicitud para ejecutar contra el
proyecto 42 real. Si no se envía zona no se declara una ubicación comprobada.
Los ejemplos no deben contener access tokens, contraseñas, QR reutilizables ni
ubicaciones personales.

## Errores y reacción del cliente

| Situación                    | Interpretación                                                                                     |
| ---------------------------- | -------------------------------------------------------------------------------------------------- |
| 400                          | Cuerpo o QR inválido; corregir los datos.                                                          |
| 401                          | Autenticación ausente/no aceptada, expiración o cliente inválido; recuperar sesión.                |
| 403                          | Rol o propiedad insuficiente; reintentar login no concede privilegios.                             |
| 404                          | Recurso no encontrado; en capacidades de creación puede indicar backend sin el contrato requerido. |
| 409                          | Conflicto de identidad, UUID, historial o relación según el endpoint.                              |
| 422                          | Regla de negocio, estado, cupo, presencia o geolocalización incumplida.                            |
| 408, 429, 5xx o fallo de red | Fallo temporal: la cola compatible conserva pendientes.                                            |

`ResultBoundary.kt` convierte errores HTTP/red en `AppException` y `ErrorCode`.
La sincronización conserva también las operaciones ante error de sesión, para
recuperar autenticación, y rechaza los errores definitivos de negocio. Las
cancelaciones de corrutina se propagan. El rechazo del formulario Hosted UI
no se documenta como un 401 observado en esta API.

## OpenAPI, infraestructura y comprobación

El recorrido de negocio es Android → API Gateway → Nginx en EC2 → Spring Boot
→ PostgreSQL. Cognito autentica por un flujo separado y aporta claves para
validar JWT; no es un salto obligatorio entre cada petición y EC2.

En el despliegue comprobado el 4 de diciembre de 2026 se publicaban:

- [Swagger UI](https://yw4llkw0lb.execute-api.us-east-1.amazonaws.com/swagger-ui/index.html).
- [OpenAPI JSON](https://yw4llkw0lb.execute-api.us-east-1.amazonaws.com/v3/api-docs).

La disponibilidad pública depende de `app.openapi.public`; mostrar Swagger no
abre las rutas privadas de negocio. Un informe histórico de Swagger pendiente no
sustituye esa comprobación fechada ni garantiza disponibilidad futura del Learner Lab.
Los contratos anteriores se contrastan con los controladores en `Backend/`;
este documento no afirma que todos los errores se hayan reproducido manualmente.
