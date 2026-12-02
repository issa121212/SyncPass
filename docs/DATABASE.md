# Persistencia local

Room es la capa Android sobre SQLite. `data/local/SyncPassDatabase.kt` declara versión 6, crea una base por cuenta y expone `SyncPassDao` y `RecintoDao`. No es PostgreSQL: PostgreSQL es la base del backend compartido y sus detalles ampliados permanecen en `docs_2/`.

| Tabla / entidad | Propósito y campos relevantes |
|---|---|
| `proyectos` / `ProyectoEntity` | Caché de proyectos, responsable, estado, código público y estado de sincronización. |
| `eventos` / `EventoEntity` | Caché de evento, proyecto, fecha, cupos, inscritos/presentes, zona, QR, estado y marcas personales. |
| `perfil` / `PerfilEntity` | Perfil y roles de la cuenta de la base actual. |
| `pendientes` / `PendienteEntity` | Operaciones con `clientUuid` como clave, momento, QR, ubicación, encuesta, error y rechazo. |
| `recintos_locales` / `RecintoEntity` | Recintos exclusivos del dispositivo/cuenta: nombre, dirección, coordenadas y radio. |
| `creaciones` / `CreationEntity` | Creaciones offline; `clientUuid` tiene índice único, con estado, payload y vínculo local/remoto. |

`SyncPassDao` ofrece consultas observables para proyectos, eventos, perfil, conteo de pendientes y rechazadas; además usa transacciones para reemplazar catálogos, encolar, reasignar IDs y confirmar creaciones. `RecintoDao` maneja el CRUD local.

Las migraciones 1→2, 2→3, 3→4, 4→5 y 5→6 preservan datos al añadir responsable, recintos, ubicación, rechazo, cola de creaciones, estados y códigos públicos. No hay fallback destructivo configurado. Cada entidad local, DTO remoto y modelo de dominio tiene responsabilidad propia: el mapper `toDomain()` no persiste nada por sí mismo.
