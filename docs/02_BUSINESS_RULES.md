# Reglas de negocio

## Identidad, autorización y responsables

Cognito autentica; el backend valida firma, issuer, expiración, `token_use=access` y `client_id` antes de crear la autenticación de Spring. Android usa el ID token para nombre visible, no para autorizar API. `DOCENTE` opera solo recursos propios; `ADMIN` puede operar los de cualquier responsable. `VOLUNTARIO` puede recibir, no crear proyectos. Las cuentas multirrol combinan permisos aplicables.

### Cuenta inexistente, grupos y registro

- Sin cuenta Cognito o con credenciales rechazadas no se obtiene una sesión válida.
  El rechazo del formulario de Cognito no debe confundirse con un 401 de la API.
- Con access token válido pero sin grupos reconocidos, `CognitoRoles.normalizeOrDefault`
  asigna `PARTICIPANTE`. Ocurre también si todos los grupos son ajenos a SyncPass.
  No es una autorización para tokens fabricados, vencidos o de otro emisor/cliente.
- Un grupo reconocido se normaliza al rol correspondiente; `estudiante` se convierte
  en `VOLUNTARIO`. No se agrega `PARTICIPANTE` por defecto cuando ya hay roles
  reconocidos. Las cuentas multirrol reciben sus capacidades combinadas.
- `POST /api/auth/registro` solo admite el alta básica de participante. `AuthService`
  fija ese rol; el usuario no elige privilegios de docente, voluntario o ADMIN.
  Esos permisos requieren asignación autorizada de grupos en Cognito.
- Una identidad Cognito válida puede no tener todavía una fila en PostgreSQL.
  El backend sincroniza su perfil por `issuer/sub` al procesar la sesión verificada.
  La coincidencia de correo por sí sola no vincula ni sustituye otra cuenta.
- Los roles se derivan del token presentado. Tras cambiar grupos se debe obtener
  un token nuevo; no se promete revocación inmediata de todos los JWT ya emitidos.
  Al sincronizar ese token, el perfil no conserva privilegios que ya no contiene.

Los escenarios de confirmación de cuenta, recuperación y errores están ampliados
en [Acceso Cognito y roles](../docs_2/35-ACCESO-COGNITO-Y-ROLES.md).

## Proyectos, eventos y códigos

Los proyectos y eventos tienen identificador interno numérico y código público asignado por servidor (`PRY`/`EVT`); el código no sustituye al ID de relación. El proyecto no se elimina si tiene eventos. El evento se cancela para conservar historial y no se elimina si existe historial incompatible. Estado, fechas, relación proyecto-evento, campos requeridos, latitud/longitud juntas y cupo no menor a inscritos se validan de nuevo en backend. Cupo cero significa sin límite.

## Inscripción, presencia y encuesta

Inscribirse no confirma presencia. El QR se presenta ante recepción autorizada; el servidor valida titular, QR, evento abierto, cupo, receptor y UUID. Un QR de otro evento se rechaza. La asistencia puede inscribir al participante si hay cupo. La automarcación está denegada. La encuesta exige presencia confirmada y guarda/actualiza la respuesta del titular; el responsable puede consultarlas.

## Ubicación y recepción

Para eventos con zona, Android obtiene ubicación con permiso y envía latitud, longitud, precisión y momento de captura. `AttendanceLocationPolicy` evalúa completitud, antigüedad, precisión y radio. En `AUDIT` registra el resultado sin bloquear la captura; en `ENFORCE` un incumplimiento responde 422. Android no genera coordenadas ni declara ubicación comprobada si no la obtuvo. La excepción controlada para recepción web se identifica por `client_id` verificado y no modifica la geocerca de Android.

## Operación local y errores

Room guarda catálogo, recintos, pendientes y creaciones. Los UUID de asistencia y creación hacen seguros los reintentos de la misma operación, no autorizan cambiar sus datos. Fallos de red, 408, 429 y 5xx quedan reintentables; reglas 4xx se marcan rechazadas. `401` indica token/sesión/cliente inválido o expirado; `403`, falta de rol o propiedad; `409`, conflicto de historial, cupo o UUID; `422`, regla de negocio o geolocalización incumplida.
