# Casos de uso y flujos

Cada caso distingue efecto local de confirmación remota. Una operación pendiente no es un resultado definitivo.

## UC-01 — Iniciar/cerrar sesión

**Actor:** cualquier persona. **Objetivo:** acceder con su identidad. **Precondición:** configuración Cognito válida. **Flujo:** `LoginScreen` abre Hosted UI; el callback entrega tokens a `SessionStore`; `SessionViewModel` inicia `refrescar()` y navega según roles. Cerrar sesión limpia tokens y el componente de cuenta. **Alternativas:** callback inválido, expiración o 401 requieren iniciar sesión. **Conexión:** necesaria para Cognito y actualización; catálogo previo puede seguir visible solo dentro de su cuenta. **Efectos:** sesión cifrada y caché Room por `issuer/sub`.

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
