# Validación final de Android posterior a la PR #29

## Alcance revisado

Esta revisión parte de `develop` después de integrar la PR #29 (base
`730b1350e0e9ec2dd895c1111a90800f07bac811`, 3 de diciembre de 2026). No
repite la reorganización previa: corrige fallos que esa integración dejó al
compilar y valida sus fronteras reales.

Se corrigieron tres puntos acotados:

- `SessionViewModel` restaura y activa `SessionTokens`, sin exponer
  `CognitoTokens` ni `SessionStore` a presentación.
- `StoredSessionPort` ya no mantiene una copia mutable de los tokens. Obtiene
  el snapshot del único almacenamiento (`SessionStore`) y no convierte un
  `accessToken` nulo en una sesión de dominio.
- `EventDetailRepository` y `AttendanceRepository` declaran las lecturas que
  sus ViewModels utilizan (`proyectos` y `observarEvento`). Así se conserva la
  dependencia por capacidad sin volver al contrato amplio ni a una
  implementación concreta.

La revisión estática no encontró imports de Retrofit, Room ni del paquete de
datos en `ui/`, ni dependencias Android, Compose, Room o Retrofit en
`domain/`. `SyncPassButton` tiene usos reales en gestión y editor; el editor
compartido usa `FechaHoraFields`. La protección contra envíos simultáneos sigue
en los ViewModels, además del bloqueo visual del botón.

## Comprobaciones nuevas

Ejecutadas localmente el 3 de diciembre de 2026, tras las correcciones:

| Comando | Resultado | Alcance |
| --- | --- | --- |
| `:app:compileDebugKotlin :app:compileDebugUnitTestKotlin :app:compileDebugAndroidTestKotlin` | Aprobado | App, pruebas unitarias e instrumentadas compilan. |
| `:app:check` | Aprobado | Lint y 141 pruebas locales: 0 fallidas, 0 errores, 0 omitidas. |
| `:app:assembleDebug` | Aprobado | APK debug generado. |
| `:app:createDebugUnitTestCoverageReport` y `:app:verifyDebugUnitTestCoverage` (incluidas en `check`) | Aprobado | Cobertura local JUnit: 85,25 % (4329/5078 líneas); mínimo configurado: 70 %. |

La cifra se generó para este árbol corregido; no suma backend, web ni pruebas
instrumentadas. También se comprobó `git diff --check`, la lista exacta de
ocho documentos principales y que no quedan referencias activas a
`PREPARAR_RUN.ps1`, `prepareSyncPassLocal` ni una tarea Before Run que inicie
servicios locales. Las menciones que permanecen son históricas y están
marcadas como retiradas.

## Límites de esta ejecución

No había dispositivo o emulador conectado, por lo que no se ejecutaron pruebas
instrumentadas: sólo se compiló su código. Tampoco se realizó validación contra
EC2, autenticación real, cámara, ubicación, QR, sincronización remota u
operaciones con datos de prueba; esas comprobaciones requieren un entorno y
una sesión que debe manejar la persona usuaria. No se modificó backend, EC2,
PostgreSQL ni Cognito.

La compilación mostró advertencias existentes de APIs de ubicación/cámara y de
JDK 25; no impidieron `check` ni el ensamblado. El trabajo futuro debe revisar
esas advertencias por separado, sin ocultarlas mediante exclusiones.

## Diagramas y Figma

La matriz de esta sección conserva el estado de aquella revisión. Para el
inventario vigente de vistas, capturas y pendientes consultar
[VIEWS_AND_BACKLOG.md](VIEWS_AND_BACKLOG.md). La consulta actual del prototipo
usa un único enlace con selección de vista; la falta de enlaces individuales
de frames no se trata como ausencia del prototipo.

Los C4 de `docs/ARCHITECTURE.md` fueron contrastados con las rutas finales: C1
distingue actores y Cognito; C2 conserva Android/Web → API Gateway → Nginx en
EC2 → Spring Boot → PostgreSQL, con Room dentro del dispositivo; C3 incorpora
contratos, adaptador de sesión, mappers, fuentes, sincronización, Worker y
Hilt como composición.

| Vista o función | Rol | Pantalla o archivo real | Frame de Figma | Estado | Pendiente |
| --- | --- | --- | --- | --- | --- |
| Inicio y dashboard | Docente, participante, estudiante/voluntario, ADMIN | `MainActivity.kt` y pantallas bajo `ui/` | No proporcionado | Implementado; no validado contra EC2 en esta ejecución | Enlace al diseño y acceso del evaluador. |
| Gestión y editor de eventos | Docente/ADMIN autorizado | `ui/gestion/GestionScreen.kt`, `ui/event/EventoEditorDialog.kt` | No proporcionado | Implementado; campos de fecha/hora integrados | Frame y recorrido navegable. |
| QR y recepción | Estudiante/voluntario autorizado | `ui/scanner/QrScannerScreen.kt` | No proporcionado | Implementado; no ensayado con cámara/EC2 ahora | Prototipo, permiso real y geocerca controlada. |
| Inscripción, credencial y encuesta | Participante | Pantallas y ViewModels bajo `ui/event/` | No proporcionado | Implementado; no ensayado contra EC2 ahora | Enlaces, acceso de evaluación y datos de prueba. |

Las capturas y el prompt se conservan en `docs_2/prototypes/android/`. Son
referencias reales, no la prueba de un prototipo ni de todas las operaciones
backend.

El 3 de diciembre de 2026 el equipo proporcionó el
[prototipo Android en Figma Make](https://www.figma.com/make/XRSBaaciz04hOXFUU4plPC/mockup-app).
La herramienta de lectura web no pudo abrirlo, por lo que no se afirma acceso
sin permisos, navegación validada ni fidelidad a la app. No se recibió un
enlace separado al archivo de diseño editable. Las celdas «No proporcionado»
de la matriz se refieren a los frames específicos, todavía sin identificar;
el enlace general ya está disponible. No se conectó Figma al backend.
