# Reglas de negocio

## Identidad, autorización y responsables

Cognito autentica; el backend valida firma, issuer, expiración, `token_use=access` y `client_id` antes de crear la autenticación de Spring. Android usa el ID token para nombre visible, no para autorizar API. `DOCENTE` opera solo recursos propios; `ADMIN` puede operar los de cualquier responsable. `VOLUNTARIO` puede recibir, no crear proyectos. Las cuentas multirrol combinan permisos aplicables.

## Proyectos, eventos y códigos

Los proyectos y eventos tienen identificador interno numérico y código público asignado por servidor (`PRY`/`EVT`); el código no sustituye al ID de relación. El proyecto no se elimina si tiene eventos. El evento se cancela para conservar historial y no se elimina si existe historial incompatible. Estado, fechas, relación proyecto-evento, campos requeridos, latitud/longitud juntas y cupo no menor a inscritos se validan de nuevo en backend. Cupo cero significa sin límite.

## Inscripción, presencia y encuesta

Inscribirse no confirma presencia. El QR se presenta ante recepción autorizada; el servidor valida titular, QR, evento abierto, cupo, receptor y UUID. Un QR de otro evento se rechaza. La asistencia puede inscribir al participante si hay cupo. La automarcación está denegada. La encuesta exige presencia confirmada y guarda/actualiza la respuesta del titular; el responsable puede consultarlas.

## Ubicación y recepción

Para eventos con zona, Android obtiene ubicación con permiso y envía latitud, longitud, precisión y momento de captura. `AttendanceLocationPolicy` evalúa completitud, antigüedad, precisión y radio. En `AUDIT` registra el resultado sin bloquear la captura; en `ENFORCE` un incumplimiento responde 422. Android no genera coordenadas ni declara ubicación comprobada si no la obtuvo. La excepción controlada para recepción web se identifica por `client_id` verificado y no modifica la geocerca de Android.

## Operación local y errores

Room guarda catálogo, recintos, pendientes y creaciones. Los UUID de asistencia y creación hacen seguros los reintentos de la misma operación, no autorizan cambiar sus datos. Fallos de red, 408, 429 y 5xx quedan reintentables; reglas 4xx se marcan rechazadas. `401` indica token/sesión/cliente inválido o expirado; `403`, falta de rol o propiedad; `409`, conflicto de historial, cupo o UUID; `422`, regla de negocio o geolocalización incumplida.
