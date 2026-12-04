# Flujo de datos

Describe cómo viajan acciones, lecturas y escrituras entre Compose, ViewModels,
contratos, repositorios, Room y API. La política es local/remota por operación;
no toda la aplicación funciona offline.

## Flujo reactivo de lectura

```text
Compose observa UiState
  ← ViewModel combina Flow/StateFlow
  ← contratos de dominio
  ← repositorio transforma entidades
  ← Flow del DAO / Room
```

Una acción Compose llama al ViewModel y este invoca un contrato por capacidad.
`HomeViewModel` solicita `HomeRepository.refrescar()` al inicializarse.
`SyncPassRepository` descarga `api.me()`, QR si el rol es participante, proyectos y
eventos; los DTO se convierten con `toEntity()` y el DAO persiste el catálogo.
Los `Flow` actualizan las pantallas. La UI no llama directamente a Retrofit.

Room es la fuente observable para catálogo y perfil; algunas consultas de detalle,
asistentes y encuestas también devuelven resultados remotos al ViewModel. No se
promete que absolutamente toda respuesta del servidor esté cacheada en Room.
`toDomain()` transforma una representación; no crea tablas ni persiste datos.

## Escritura confirmada y actualización de caché

Para editar un evento remoto: View → ViewModel → `EventDetailRepository` →
`SyncPassRepository` → DTO Request → Retrofit/OkHttp → API.
Tras confirmar, Response → mapper → Entity → DAO → Flow → UiState.
Eliminar remoto llama primero a la API y después retira la caché correspondiente.
Un 403 o conflicto no se convierte en una eliminación local exitosa.

## Qué puede conservarse offline

| Operación              | Condición y resultado local                                                                                                   |
| ---------------------- | ----------------------------------------------------------------------------------------------------------------------------- |
| Consultar catálogo     | Muestra lo ya descargado de esa cuenta; no inventa catálogo en una instalación nueva.                                         |
| Crear proyecto/evento  | Requiere perfil docente/ADMIN cacheado; guarda creación con UUID e ID negativo y puede encadenar evento a proyecto pendiente. |
| Inscribir              | Solo evento confirmado (`id > 0`); un fallo de red/temporal encola. No confirma por sí mismo cupo remoto.                     |
| Capturar asistencia    | Solo evento confirmado; la captura autorizada/admisible se guarda durablemente y puede quedar pendiente.                      |
| Responder encuesta     | Guarda en cola y marca localmente; el servidor decidirá la validez final, incluida presencia.                                 |
| CRUD de recintos       | Exclusivamente local; no se sincroniza con otro dispositivo.                                                                  |
| Editar/eliminar remoto | Requiere conexión; no hay sincronización universal de estas mutaciones.                                                       |
| Primer login Cognito   | Requiere conexión; no se sustituye por Room.                                                                                  |

Las marcas locales de inscripción/encuesta pueden ser optimistas. El contador de
pendientes y los rechazos forman parte del resultado; una bandera aislada no
acredita éxito remoto. El DAO reaplica marcas pendientes al reemplazar el catálogo.

## Cola, orden y capacidades

1. `OfflineCreations` persiste entradas en `creaciones` mediante transacciones Room.
2. Al sincronizar consulta `GET /api/sync/capabilities`.
3. Sin capacidad idempotente mantiene los datos locales y explica que no puede confirmarlos.
4. Envía proyectos primero mediante `POST /api/proyectos` con `clientUuid`.
5. Reasigna ID local/relaciones cuando obtiene el proyecto remoto.
6. Envía eventos mediante `POST /api/eventos` con proyecto remoto y el UUID de la creación.
7. Procesa `pendientes`: inscripción → asistencia → encuesta.
8. Confirma o conserva cada operación, sin generar un UUID nuevo para el mismo reintento.

La cola actual usa solicitudes individuales. Que `SyncPassApi` declare endpoints
batch no significa que `sincronizar()` los utilice.
`Mutex` serializa sincronización y cambios coordinados dentro del repositorio.
Una relación pendiente no se resuelve inventando un ID del servidor.

## Errores y reintentos

| Resultado                        | Comportamiento de la sincronización                                                                                                                       |
| -------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Confirmación válida              | Actualiza entidades/IDs; limpia operaciones confirmadas cuando corresponde.                                                                               |
| Red, 408, 429 o 5xx              | Conserva pendiente y permite reintento.                                                                                                                   |
| Sesión inválida / 401            | Conserva la operación para recuperar autenticación. No reintenta credenciales mediante el payload ni convierte ese caso en rechazo permanente de negocio. |
| Error de negocio no reintentable | Marca rechazado y conserva el motivo; no repite indefinidamente.                                                                                          |
| Dependiente de evento con fallo  | Bloquea las operaciones siguientes de ese evento durante ese intento.                                                                                     |
| Cancelación de corrutina         | Se propaga; no se transforma en un error de usuario cualquiera.                                                                                           |

Las categorías se traducen en `data/remote/ResultBoundary.kt`; las decisiones de
cola están en `SyncPassRepository` y `OfflineCreations`.

## Segundo plano y separación de cuentas

`SyncScheduler` programa trabajo periódico de 15 minutos y trabajo puntual con
restricción de red. El Worker comprueba sesión vigente y obtiene las operaciones
de la cuenta activa mediante el entry point Hilt. Android decide cuándo ejecutarlo;
15 minutos no es una promesa de entrega exacta o inmediata.

`SyncPassDatabase.obtener(context, accountKey)` usa un hash de `issuer/sub` para el
nombre de la base. `AccountComponent` liga cliente HTTP, repositorio y base a esa
cuenta; el interceptor impide usar el cliente con otra identidad o sesión vencida.
Al cerrar/cambiar sesión se invalida el ámbito privado y el componente activo.
Eso no significa borrar físicamente todas las bases Room del dispositivo.

Si EC2 está caído, Cognito puede seguir respondiendo. No se puede confirmar datos
remotos, aunque haya sesión y caché propia. La respuesta posterior del servidor
decide qué operaciones se confirman o se rechazan.
