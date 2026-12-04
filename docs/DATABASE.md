# Persistencia local

Define el esquema Room/SQLite de Android, sus DAO y migraciones. PostgreSQL
pertenece a `Backend/` en EC2; no es la misma base y no se describe como Supabase.

## Base y separación por identidad

`data/local/SyncPassDatabase.kt` declara versión 6 y seis entidades. El nombre
`syncpass-<hash>.db` se deriva de SHA-256 de la clave de cuenta `issuer/sub`.
`obtener(context, accountKey)` mantiene instancias por cuenta y expone
`SyncPassDao` y `RecintoDao`.

El hash del nombre no cifra el archivo ni sustituye las autorizaciones de API.
Los datos locales no se comparten automáticamente entre cuentas o dispositivos.

## Tablas, claves y campos

| Tabla / entidad                      | Clave                                              | Datos y propósito                                                                                                               |
| ------------------------------------ | -------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| `proyectos` / `ProyectoEntity`       | `id: Long`                                         | Catálogo, responsable, fechas, estado, código público, `syncState` y error. ID negativo mientras la creación es local.          |
| `eventos` / `EventoEntity`           | `id: Long`                                         | `proyectoId`, fecha/hora, cupos y contadores, zona, QR, marcas personales, código público y estado de sincronización.           |
| `perfil` / `PerfilEntity`            | `id: Int = 1`                                      | Una fila de perfil en esa base: `usuarioId`, nombre, email, roles y contenido QR. No almacena la contraseña ni el access token. |
| `pendientes` / `PendienteEntity`     | `clientUuid: String`                               | Tipo, evento, QR, momento, ubicación/precisión, encuesta, sincronizado, rechazado y motivo de error.                            |
| `recintos_locales` / `RecintoEntity` | `id: Long` autogenerado                            | Nombre, dirección, coordenadas opcionales y radio. Catálogo exclusivamente local.                                               |
| `creaciones` / `CreationEntity`      | `id: Long` autogenerado; índice único `clientUuid` | Tipo, payload JSON, proyecto vinculado, ID remoto, estado y error de creación.                                                  |

`proyectoId` representa una relación en la aplicación. `Entities.kt` no declara
foreign keys Room para estas tablas; no se inventan restricciones SQL que no
existen en las anotaciones. Las reglas y transacciones coordinan las relaciones.
`PENDIENTE`, `CONFIRMADO` y `RECHAZADO` describen sincronización, no el estado
operativo PROGRAMADO/CANCELADO del evento.

## Responsabilidad de los DAO

`SyncPassDao` observa perfil, proyectos, eventos, contadores y rechazados mediante
Flow. Además consulta filas locales, encola operaciones, actualiza marcas y
confirma creaciones. `RecintoDao` concentra el CRUD de recintos.

Las transacciones de `encolarProyecto` y `encolarEvento` guardan creación y entidad
local de forma conjunta. La clave negativa corresponde a `-id` de la creación.
`confirmarProyecto` guarda el remoto, reasigna eventos y creaciones dependientes,
retira el proyecto local y marca confirmación. `confirmarEvento` reemplaza el
local por el remoto. El contador no crea por sí mismo una confirmación de API.

Los mappers separan DTO, Entity y modelo de dominio. `EventoEntity.toDomain()`
solo construye el modelo; quien escribe Room es el DAO solicitado por datos.

## Migraciones incrementales

| Paso  | Cambio implementado                                                                  |
| ----- | ------------------------------------------------------------------------------------ |
| 1 → 2 | Agrega `responsableId` a proyectos y crea `recintos_locales`.                        |
| 2 → 3 | Agrega `rechazado` a pendientes.                                                     |
| 3 → 4 | Agrega el momento de ubicación `ubicacionEn`.                                        |
| 4 → 5 | Agrega estado/error de sincronización, crea `creaciones` y su índice único por UUID. |
| 5 → 6 | Agrega `codigoPublico` a proyectos y eventos.                                        |

Las migraciones se registran con `addMigrations`; no hay fallback destructivo
configurado. Son cambios incrementales y no una garantía universal frente a
cualquier corrupción o modificación externa. `exportSchema=false`: no se afirma
que exista un historial JSON de schemas exportados por Room.

## Sesión y seguridad del almacenamiento

Los tokens no se guardan en una supuesta `UserEntity` ni en esta base. `SessionStore`
guarda un payload cifrado de access/ID token en SharedPreferences;
`TokenVault` usa AES-GCM con clave de Android Keystore. No usa DataStore ni
`EncryptedSharedPreferences` como librería de almacenamiento en este flujo.
Descarta refresh token y requiere un login nuevo al vencer la sesión.

El cifrado del payload de sesión no cifra Room. Nombre de cuenta hasheado,
separación por cuenta y cifrado de tokens resuelven responsabilidades diferentes.
Los QR y datos del catálogo local requieren revisión antes de publicar capturas
o respaldos. El cifrado de Room permanece como mejora futura, no como capacidad
implementada.
