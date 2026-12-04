# Reglas de negocio

Define las validaciones que anticipa Android y que el backend aplica de forma
definitiva. Las reglas locales mejoran la interacción; no sustituyen permisos ni
confirmación remota.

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

Room guarda catálogo, recintos, pendientes y creaciones. Los UUID de asistencia y creación hacen seguros los reintentos de la misma operación, no autorizan cambiar sus datos. En la sincronización, red, 408, 429 y 5xx dejan operaciones pendientes. Los errores de sesión también conservan la cola para recuperar la autenticación; no se consideran un rechazo definitivo de los datos. Los demás errores de negocio no reintentables se marcan rechazados. `401` indica token/sesión/cliente inválido o expirado; `403`, falta de rol o propiedad; `409`, conflicto de historial, identidad o UUID; `422`, regla de negocio o geolocalización incumplida.

## Validación de entrada y presentación

| Campo o acción                 | Regla implementada en Android                                                                                                                             |
| ------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Nombre de proyecto/evento      | Obligatorio, máximo 160 caracteres.                                                                                                                       |
| Descripción                    | Máximo 4.000 caracteres.                                                                                                                                  |
| Área temática y unidad vecinal | Máximos 80 y 160 caracteres, respectivamente.                                                                                                             |
| Fechas del proyecto            | Fechas válidas; si hay inicio y fin, fin no puede ser anterior al inicio.                                                                                 |
| Fecha/hora de evento           | Fecha y hora separadas en UI; el dominio comprueba el valor ISO combinado. No se afirma una regla general de fecha futura que no existe en `EventoRules`. |
| Cupos                          | Entero no negativo; cero significa sin límite. Al editar, no reducir por debajo de los inscritos, salvo cero.                                             |
| Recinto y dirección del evento | Máximos 160 y 240 caracteres.                                                                                                                             |
| Coordenadas                    | Ambas presentes o ambas ausentes, finitas; latitud entre -90 y 90 y longitud entre -180 y 180.                                                            |
| Radio                          | Entre 1 y 50.000 metros.                                                                                                                                  |
| Encuesta                       | Satisfacción y utilidad enteras de 1 a 5; comentario opcional.                                                                                            |
| Envío de formulario            | Estado ocupado deshabilita acciones y la coordinación evita envíos simultáneos; error de guardado no descarta el borrador.                                |

Fuentes: `domain/model/ProyectoRules.kt`, `EventoRules.kt`, validaciones del editor
y DTO/reglas del backend. El formulario Android no valida una contraseña propia:
la contraseña y sus desafíos se introducen en Hosted UI, según Cognito.

## Geocerca: precisión, tiempo y distancia

Para un evento Android con zona, el backend comprueba:

1. Coordenadas, radio, precisión, instante de ubicación e instante de captura completos.
2. Precisión positiva y no superior al menor valor entre 100 m y la mitad del radio.
3. Ubicación no posterior a la captura y con antigüedad máxima de dos minutos
   respecto de esa captura, no respecto del momento de sincronización.
4. Captura de como máximo 24 horas respecto del servidor y sin adelantarse más
   de 30 segundos a su reloj.
5. `distancia al centro + precisión <= radio`. La incertidumbre no amplía la zona.

En `ENFORCE`, un incumplimiento geográfico del endpoint responde 422. Android
puede detectar el problema antes de enviar HTTP y mostrar un mensaje como
«Acércate al centro de la zona»; ese rechazo local no se describe como una
respuesta HTTP observada. Un evento sin coordenadas recibe `SIN_ZONA`, no una
ubicación verificada. Una asistencia aceptada con zona puede quedar `VALIDADA`.

La política por defecto del constructor del backend es `AUDIT`; el despliegue
EC2 comprobado el 4 de diciembre estaba configurado en `ENFORCE`. El código y
la configuración del entorno son cosas distintas. El canal web autorizado puede
recibir `WEB_NO_VERIFICADA`; no se usa esa excepción en Android.

Un reintento de asistencia ya confirmada puede devolver el registro existente
antes de evaluar una captura nueva. Para probar realmente el rechazo geográfico
se utiliza un participante sin asistencia previa en ese evento.

## Identidad de recursos y límites del QR

Se permiten nombres repetidos. La relación usa ID interno y la referencia visible
usa el código público; antes de sincronizar puede mostrarse código pendiente.
El QR es un contenido de negocio renderizado como imagen, no un JWT Cognito.
No se documenta firma ni caducidad del QR que el código no implementa.
