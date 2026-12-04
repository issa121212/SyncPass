# Casos de uso y flujos

Cada caso distingue efecto local de confirmación remota. Una operación pendiente no es un resultado definitivo.

## UC-01 — Iniciar/cerrar sesión

**Actor:** cualquier persona con cuenta Cognito. **Objetivo:** acceder con su identidad. **Precondición:** configuración Cognito válida. **Flujo:** `LoginScreen` abre Hosted UI; el callback entrega el resultado de autenticación y `SessionViewModel` guarda la sesión mediante `SessionPort` e inicia el ámbito privado de la cuenta. `HomeViewModel` solicita `refrescar()` y la interfaz presenta las capacidades del perfil. Cerrar sesión limpia tokens y el componente de cuenta. **Alternativas:** callback inválido, expiración o 401 requieren iniciar sesión. **Conexión:** necesaria para Cognito y actualización; catálogo previo puede seguir visible solo dentro de su cuenta. **Efectos:** sesión cifrada y caché Room por `issuer/sub`.

| Caso alternativo | Resultado y siguiente paso |
|---|---|
| No tiene cuenta en Cognito | No completa el login. Debe obtener una cuenta mediante el procedimiento de alta habilitado para el entorno. No se crea una sesión de invitado. |
| Contraseña incorrecta o acceso rechazado | Cognito informa el rechazo; la persona revisa sus credenciales o usa la recuperación disponible. El texto exacto depende del proveedor. |
| Cuenta pendiente de confirmación o desafío | Completa el procedimiento de Cognito. Crear una cuenta no equivale a estar autenticado ni elimina sus requisitos de confirmación. |
| Cuenta válida sin grupo reconocido | El backend asigna `PARTICIPANTE`; no obtiene funciones de recepción ni gestión. |
| Cuenta válida con grupo docente, estudiante/voluntario o ADMIN | Se aplican las capacidades normalizadas y las restricciones de responsable correspondientes. |
| Identidad válida aún no registrada en PostgreSQL | El backend sincroniza el perfil por `issuer/sub`. Un conflicto de vinculación no se resuelve sobrescribiendo otra cuenta por correo. |
| Token ausente, inválido o expirado en la API | 401; debe recuperar una sesión válida. Tener una fila local o conocer un ID no sustituye la autenticación. |
| Sesión válida sin permiso para una acción | 403 por rol o propiedad. Repetir el login no concede automáticamente el permiso faltante. |
| Sin conexión al intentar el primer login | No puede completar Cognito. La caché de una sesión anterior no sirve para crear una identidad nueva. |
| Cognito responde, pero el backend no está disponible | El login y la carga del perfil son pasos distintos. La app no puede confirmar operaciones remotas; solo dispone de datos y operaciones locales compatibles, si existen para esa cuenta. |

El registro público del backend crea participantes; no es un selector libre de
roles. Android utiliza Hosted UI y no presenta en este flujo un formulario nativo
que envíe contraseñas al backend. La disponibilidad de autorregistro y recuperación
en Hosted UI debe comprobarse en el entorno, según se explica en
[Acceso Cognito y roles](../docs_2/35-ACCESO-COGNITO-Y-ROLES.md).

## UC-02 — Dashboard y gestión

**Actor:** docente/ADMIN; voluntario para recepción; participante para inscripción. **Objetivo:** ver acciones autorizadas. `HomeScreen` y `GestionScreen` consumen `HomeUiState`/`GestionViewModel`; el menú se adapta a roles. Docente crea proyecto y evento; participante se inscribe; docente responsable o ADMIN edita/cancela/elimina cuando el servidor lo permite. Los formularios validan antes de enviar y conservan datos si falla. La gestión de recintos es local. Requiere conexión salvo recintos y creación offline admitida.

## UC-03 — QR y asistencia

**Actor:** participante y recepción autorizada. **Objetivo:** confirmar presencia. Participante obtiene su QR; voluntario, docente responsable o ADMIN selecciona evento, concede cámara en `AttendanceScannerScreen`, escanea y confirma. `ScannerViewModel` solicita ubicación cuando hay zona, crea la captura y llama al repositorio. Error de cámara, QR inválido, permiso, radio, cupo o autorización se informa; la cámara se libera al salir. La captura se guarda primero localmente si corresponde y solo es confirmada tras respuesta del backend.

## UC-04 — Encuestas y consulta

**Actor:** participante presente; docente responsable/ADMIN. **Objetivo:** responder o consultar evaluación. El participante ingresa valores 1–5 y comentario opcional; se encola y se sincroniza. El backend exige presencia. El responsable consulta resultados del evento. Sin red, la respuesta queda pendiente; un rechazo de negocio no se reintenta indefinidamente.

## UC-05 — Sin conexión, recuperación e idempotencia

**Actor:** cuenta ya autenticada con perfil/catálogo descargado. Proyectos y eventos pueden crearse localmente con UUID; recintos operan locales. Inscripción, asistencia y encuesta pueden quedar pendientes ante fallo reintentable. `SyncWorker`/acción de sincronizar procesa creaciones antes de dependientes, luego inscripción, asistencia y encuesta. Una respuesta definitiva actualiza Room; una transitoria conserva la cola. Al reintentar se conserva el mismo UUID. Con backend apagado no se puede autenticar, refrescar ni confirmar cambios.

## Recorrido completo

Un docente crea proyecto y evento; un participante se inscribe y presenta QR; un voluntario o docente responsable registra la asistencia; luego el participante responde encuesta y el docente responsable consulta resultados. Cada acción que cambia datos compartidos pasa por la API y sus reglas finales.
