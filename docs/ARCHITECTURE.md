# Arquitectura

La aplicación usa una organización por capas práctica, no Clean Architecture ni MVVM estrictos: algunos repositorios contienen reglas de sincronización y coordinan Room/HTTP; las pantallas mantienen lógica visual. La dirección predominante es UI → ViewModel → contratos/repositorios → datos.

## Componentes Android

- **View:** Compose en `ui/` (`HomeScreen`, `GestionScreen`, `EventoDetalleScreen`, `AttendanceScannerScreen`) y navegación en `ui/navigation/SyncPassApp.kt`.
- **Presentación:** ViewModels (`HomeViewModel`, `GestionViewModel`, `ScannerViewModel`, `SessionViewModel`) exponen `UiState`, ejecutan corrutinas y coordinan acciones.
- **Dominio:** modelos y reglas en `domain/model/`, contratos en `domain/Repositories.kt`, errores en `domain/AppException.kt`.
- **Datos:** `SyncPassRepository`, `ApiProyectosRepository`, `RoomAsistenciasRepository` y `OfflineCreations`; Retrofit en `data/remote/`, Room en `data/local/`, mappers en `data/mapper/ModelMappers.kt`.
- **Sesión/configuración:** `SessionStore`, `TokenVault`, `AppConfig`, `CognitoAppConfig` y módulo `cognito-auth`.
- **Inyección:** Hilt crea dependencias generales y `AccountComponent`/`AccountScopeRegistry` crean API, repositorio y Room por cuenta. Los ámbitos son los declarados por esos módulos, no una promesa de aislamiento de todo objeto de UI.

Corrutinas realizan trabajo suspendido; Room expone `Flow` y los ViewModels/Compose consumen estados derivados. `SyncWorker` ejecuta sincronización en segundo plano cuando WorkManager puede hacerlo.

## C4

### C1 — Contexto

```text
Docente / voluntario / participante ──> SyncPass Android ──> API compartida
                                                     └──> Cognito (inicio de sesión)
```

### C2 — Contenedores

```text
Android (Compose, Room) ───────┐
SyncPassWeb (cliente relacionado) ──> API Gateway → Nginx/EC2 → Spring Boot → PostgreSQL
Android ───────────────────────┘                         ↑
Android Hosted UI ──────────────────────────────────── Cognito
```

Cognito participa en autenticación y emisión de tokens; Spring Boot valida el token de endpoints protegidos, por lo que Cognito no es un salto obligatorio de cada petición API.

### C3 — Componentes Android

```text
Compose screens → ViewModels/UiState → Repositories → Retrofit/OkHttp → API
                                      └→ Room DAO → SQLite → Flow → UiState
Hilt/AccountComponent crea los componentes dependientes de cuenta; WorkManager activa SyncWorker.
```

Las entidades Room, DTO y modelos de dominio son representaciones distintas. Véanse [flujo](DATA_FLOW.md), [persistencia](DATABASE.md) y [API](API_ENDPOINTS.md).
