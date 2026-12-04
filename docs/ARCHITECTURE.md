# Arquitectura

SyncPass Android aplica MVVM con separación práctica de capas; no se presenta como Clean Architecture completa. Compose no accede a Retrofit, Room ni DAO. Los ViewModels dependen de contratos de dominio por capacidad: `HomeRepository`, `ManagementRepository`, `EventDetailRepository`, `AttendanceRepository` y `SessionPort`.

## Capas y dependencias

- **View:** `ui/` muestra `UiState`, emite eventos y gestiona permisos/cámara con ciclo de vida Compose. Sus componentes no construyen dependencias ni sincronizan datos.
- **ViewModel:** `HomeViewModel`, `GestionViewModel`, `EventoDetalleViewModel`, `ScannerViewModel` y `SessionViewModel` coordinan corrutinas y estados inmutables. `SessionViewModel` usa `SessionPort`, no preferencias ni tokens Cognito.
- **Dominio:** `domain/model/`, reglas (`EventoRules`, `ProyectoRules`), errores y contratos en `domain/`. No depende de Compose, Android, Retrofit o Room.
- **Datos:** `SyncPassRepository` implementa los contratos y coordina `SyncPassApi`, Room, mappers y política de caché. `OfflineCreations` y `RoomAsistenciasRepository` tienen responsabilidad explícita sobre colas dependientes y captura durable; no son lógica de UI.
- **Infraestructura:** Retrofit/OkHttp/Gson usa DTO en `data/remote/`; Room usa entidades y DAO en `data/local/`; los mappers solo convierten representaciones.

Hilt compone los objetos. `AccountComponent` se crea por `issuer/sub`, provee API, Room y repositorio de esa cuenta, y `AccountScopeRegistry` invalida el objeto activo al cierre/cambio de sesión. Hilt no transporta datos de negocio. WorkManager activa `SyncWorker`; la sincronización continúa siendo serializada por el repositorio.

## C4

### C1 — Contexto

```mermaid
flowchart LR
  docente[Docente] --> app[SyncPass]
  voluntario[Estudiante / voluntario] --> app
  participante[Participante] --> app
  admin[ADMIN] --> app
  app --> cognito[Amazon Cognito]
  app --> api[API compartida]
```

Las personas usan Android o el cliente web según su rol. Cognito autentica y emite tokens; la API confirma permisos, reglas y cambios compartidos.

### C2 — Contenedores

```mermaid
flowchart LR
  android[Android: Kotlin, Compose, Room/SQLite] -->|Bearer access token| gateway[API Gateway]
  web[SyncPassWeb] -->|Bearer access token| gateway
  android -->|Hosted UI / tokens| cognito[Cognito]
  gateway --> nginx[Nginx en EC2]
  nginx --> spring[Spring Boot]
  spring --> postgres[(PostgreSQL)]
  spring -. valida firma con JWKS .-> cognito
```

Room/SQLite pertenece al dispositivo y no es un servidor. Cognito no interviene en cada HTTP: Spring valida el Bearer mediante sus claves públicas y persiste en PostgreSQL.

### C3 — Componentes Android

```mermaid
flowchart TB
  screens[Compose Screens y componentes] --> vm[ViewModels y UiState]
  vm --> contracts[Contratos de dominio]
  contracts --> repo[SyncPassRepository]
  vm --> session[SessionPort / SessionTokens]
  session --> storedSession[StoredSessionPort / SessionStore]
  repo --> remote[Fuente remota: Retrofit / OkHttp / DTO]
  repo --> mappers[Mappers]
  mappers --> local[Fuente local: Room DAO / entidades]
  repo --> sync[OfflineCreations y RoomAsistenciasRepository]
  remote --> api[API]
  local --> sqlite[(SQLite por cuenta)]
  sync --> local
  hilt[Hilt + AccountComponent] -. crea/injecta .-> vm
  hilt -. crea/injecta .-> repo
  worker[SyncWorker] --> repo
```

Los enlaces continuos son flujo funcional; los discontinuos son composición por
Hilt. Los contratos marcan las dependencias de presentación y las
implementaciones coordinan infraestructura. DTO, entidad Room y modelo de
dominio son distintos; `toDomain()` transforma datos, no crea tablas ni escribe
persistencia.
