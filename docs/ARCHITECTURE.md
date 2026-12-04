# Arquitectura

SyncPass Android aplica MVVM por capas; no se presenta como Clean Architecture completa. Compose no accede a Retrofit, Room ni DAO. Los ViewModels dependen de contratos de dominio por capacidad: `HomeRepository`, `ManagementRepository`, `EventDetailRepository`, `AttendanceRepository`, `SessionPort` y `AccountLifecycle`. Este último permite invalidar los recursos de una cuenta sin exponer Hilt a presentación.

## Capas y dependencias

- **View:** `ui/` muestra `UiState`, emite eventos y gestiona permisos/cámara con ciclo de vida Compose. Sus componentes no construyen dependencias ni sincronizan datos.
- **ViewModel:** `HomeViewModel`, `GestionViewModel`, `EventoDetalleViewModel`, `ScannerViewModel` y `SessionViewModel` coordinan corrutinas y estados inmutables. `SessionViewModel` usa `SessionPort` y `AccountLifecycle`; no accede a preferencias ni depende de los tipos del módulo `cognito-auth`.
- **Dominio:** `domain/model/`, reglas (`EventoRules`, `ProyectoRules`), errores y contratos en `domain/`. No depende de Compose, Android, Retrofit o Room.
- **Datos:** `SyncPassRepository` implementa los contratos y coordina `SyncPassApi`, Room, mappers y política de caché. `OfflineCreations` y `RoomAsistenciasRepository` tienen responsabilidad explícita sobre colas dependientes y captura durable; no son lógica de UI.
- **Infraestructura:** Retrofit/OkHttp/Gson usa DTO en `data/remote/`; Room usa entidades y DAO en `data/local/`; los mappers solo convierten representaciones.

Hilt compone los objetos. `AccountComponent` se crea por `issuer/sub`, provee API, Room y repositorio de esa cuenta, y `AccountScopeRegistry` invalida el objeto activo al cierre/cambio de sesión. Hilt no transporta datos de negocio. WorkManager activa `SyncWorker`; la sincronización continúa siendo serializada por el repositorio.

## Organización real del proyecto

```text
Android/
├── app/                         Módulo de la aplicación
│   └── src/main/java/com/rojas/syncpass/
│       ├── MainActivity.kt      Punto de entrada Android
│       ├── SyncPassApplication.kt Inicialización y composición Hilt
│       ├── core/                Configuración, JWT y utilidades
│       ├── di/                  Módulos, ámbito de cuenta y enlaces de contratos
│       ├── domain/              Contratos, errores, modelos y reglas
│       ├── data/
│       │   ├── local/           Room, entidades, DAO y cola durable
│       │   ├── remote/          Retrofit, DTO e interceptor
│       │   ├── mapper/          Conversiones puras
│       │   ├── repository/      Coordinación local/remota
│       │   └── session/         Persistencia cifrada y adaptador de sesión
│       ├── ui/                  Screens, ViewModels, estados y componentes
│       └── work/                Worker y programación de sincronización
└── cognito-auth/                Módulo interno AppAuth/Cognito
Backend/                         API compartida; proyecto Gradle Java separado
```

`Android/settings.gradle.kts` incluye `:app` y `:cognito-auth`. Los paquetes
`core/`, `data/`, `domain/` y `ui/` no son módulos Gradle independientes.
No se atribuyen al proyecto los módulos de ejemplo `:core:network`,
`:core:database` o `:features:login` de otra guía.

### Responsabilidad única y composición

`ApiClient` configura HTTP; el interceptor agrega Bearer para la cuenta activa.
El DAO consulta/persiste; el mapper transforma; el repositorio coordina el dato;
el ViewModel coordina la acción y el estado; Compose representa ese estado.
Esta separación de responsabilidades no significa que cada clase contenga un
solo método ni que exista un caso de uso independiente para cada botón.

Hilt genera e inyecta dependencias con `@HiltViewModel`, `@Inject`, `@Provides`
y el componente de cuenta. La selección, creación e invalidación de la cuenta
activa se coordina explícitamente mediante `AccountDependencies` y
`AccountScopeRegistry`. Por eso se describe inyección Hilt con ciclo de cuenta
explícito, no que todo objeto del programa se construya automáticamente.

### Estado, errores y navegación

`HomeUiState` es una `data class`; los ViewModels exponen `StateFlow` y consumen
`Flow` de los repositorios. No todos los estados son jerarquías `sealed`.
`ResultBoundary` convierte excepciones de datos en `AppException` con `ErrorCode`;
la cancelación de corrutinas se propaga. Las propuestas de ADT o modularización
de otra guía no se presentan como migraciones ya realizadas en SyncPass.

`ui/navigation/SyncPassApp.kt` utiliza rutas String como `home`, `gestion`,
`evento/{id}` y `scanner/{id}`, con argumento Long para el evento. No se afirma
navegación type-safe con rutas `@Serializable`. `SessionViewModel` conserva un
`ViewModelStoreOwner` privado hasta logout/cambio de cuenta; `MainActivity`
decide entre login y el área privada.

### Tecnologías y por qué están en esa capa

| Tecnología                   | Responsabilidad                                                     |
| ---------------------------- | ------------------------------------------------------------------- |
| Compose / Material 3         | Construcción visual y componentes de presentación.                  |
| Lifecycle, coroutines y Flow | Estado observable y coordinación asíncrona del ViewModel.           |
| Hilt / KSP                   | Composición e inyección; generación de código Hilt y Room.          |
| Room / SQLite                | Persistencia local por cuenta y colas durables.                     |
| Retrofit / OkHttp / Gson     | Contratos HTTP, transporte y conversión JSON de los DTO.            |
| AppAuth en `:cognito-auth`   | Hosted UI, discovery y Authorization Code con PKCE.                 |
| WorkManager                  | Trabajo diferido condicionado a red y sesión.                       |
| ZXing / CameraX / ML Kit     | Imagen QR, cámara y decodificación, respectivamente.                |
| MapLibre / LocationManager   | Mostrar mapa y obtener ubicación de la plataforma, respectivamente. |

Las versiones reales se consultan en `Android/gradle/libs.versions.toml` y los
`build.gradle.kts`; no se copian versiones de otra app por compartir tecnologías.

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
