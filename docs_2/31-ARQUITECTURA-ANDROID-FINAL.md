# Arquitectura Android final

## Diagnóstico y cambios

La revisión identificó que los ViewModels dependían del contrato amplio `SyncPassOperations` y que `SessionViewModel` usaba `SessionStore` concreto. Se introdujeron contratos de capacidad (`HomeRepository`, `ManagementRepository`, `EventDetailRepository`, `AttendanceRepository`) y `SessionPort`. Hilt conserva el componente por cuenta y entrega el contrato adecuado a cada ViewModel.

`SyncPassRepository` mantiene la coordinación de caché, API y sincronización porque esa es una responsabilidad real; `OfflineCreations` y `RoomAsistenciasRepository` conservan la coordinación especializada de operaciones dependientes. No se modificaron contratos HTTP, Room, migraciones, backend ni base remota.

## UI y automatización

Se agregaron `SyncPassButton` y `FechaHoraFields` como aplicación parcial de Atomic Design. El botón se usa en gestión y el editor compartido de eventos usa la molécula de fecha/hora, conservando formato, borrador y validación previa.

Se retiró `PREPARAR_RUN.ps1`, la tarea Gradle `prepareSyncPassLocal` y el Before Run asociado. La configuración `SyncPass` instala la app contra la URL configurada; no inicia backend, no ejecuta `adb reverse` y no obliga EC2 para Gradle o pruebas. Las referencias históricas al script se mantienen como historia y deben considerarse retiradas.

## Verificaciones y límites

Se ejecutó `git diff --check` y revisión estática de rutas/contratos. Se intentó `:app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`, pero Gradle Wrapper no pudo descargar Gradle 9.5 debido a `UnknownHostException: services.gradle.org`; por ello no se afirma compilación, cobertura ni pruebas nuevas en este entorno. Se requiere repetir `:app:check`, `:app:assembleDebug` y las instrumentadas disponibles en un entorno con la distribución de Gradle accesible.
