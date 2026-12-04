# Arquitectura

SyncPass Android aplica MVVM por capas; no se presenta como Clean Architecture completa. Compose no accede a Retrofit, Room ni DAO. Los ViewModels dependen de contratos de dominio por capacidad: `HomeRepository`, `ManagementRepository`, `EventDetailRepository`, `AttendanceRepository`, `SessionPort` y `AccountLifecycle`. Este último permite invalidar los recursos de una cuenta sin exponer Hilt a presentación.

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
  web -->|Authorization Code + PKCE| cognito
  gateway --> nginx[Nginx en EC2]
  nginx --> spring[Spring Boot]
  spring --> postgres[(PostgreSQL)]
  spring -. valida firma con JWKS .-> cognito
```

Room/SQLite pertenece al dispositivo y no es un servidor. Cognito no interviene en cada HTTP: Spring valida el Bearer mediante sus claves públicas y persiste en PostgreSQL.

### C3 — Componentes Android

```mermaid
flowchart TB
  screens[Compose Screens y componentes] -->|acciones / observación de estado| vm[ViewModels / UiState]
  vm -->|depende de| contracts[Contratos de repositorio]
  repo[SyncPassRepository] -. implementa .-> contracts
  vm -->|depende de| session[SessionPort]
  storedSession[StoredSessionPort / SessionStore] -. implementa .-> session
  vm -->|invalida recursos al cambiar de cuenta| lifecycle[AccountLifecycle]
  accounts[AccountDependencies] -. implementa .-> lifecycle
  repo -->|llamadas HTTP| remote[Retrofit / OkHttp / DTO]
  repo -->|conversiones puras| mappers[Mappers]
  repo -->|consultas y escrituras| local[Room DAO / entidades]
  repo -->|coordina| sync[OfflineCreations / RoomAsistenciasRepository]
  remote --> api[API]
  local --> sqlite[(SQLite por cuenta)]
  sync -->|persistencia| local
  hilt[Hilt / AccountComponent] -. crea e inyecta .-> vm
  hilt -. crea e inyecta .-> repo
  hilt -. enlaza .-> accounts
  worker[SyncWorker] -->|solicita sincronización| contracts
```

Las flechas continuas representan uso o dependencia, con su finalidad indicada.
Las discontinuas etiquetadas «implementa» indican realización de contratos;
las de Hilt indican composición e inyección. Las llamadas a un contrato se
resuelven en la implementación inyectada. El mapper no llama al DAO: el
repositorio transforma datos y solicita su persistencia. DTO, entidad Room y
modelo de dominio son distintos; `toDomain()` solo transforma datos.
