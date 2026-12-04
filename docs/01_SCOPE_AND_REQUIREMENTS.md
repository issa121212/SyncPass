# Alcance y requisitos

Define qué resuelve SyncPass Android, quién lo usa, sus requisitos y qué queda fuera
del entregable. Estado contrastado con el código de `develop`, revisión del 4 de
diciembre de 2026. Las metas del caso no se presentan como resultados medidos.

## Contexto y objetivo

El caso académico describe coordinación comunitaria basada en planillas, recepción lenta, baja respuesta a encuestas y conectividad intermitente. SyncPass Android digitaliza el flujo de proyectos, eventos, inscripción, recepción QR y evaluación, sin afirmar que ya consiguió las metas cuantitativas del caso.

Android es el cliente móvil y puede conservar datos/operaciones locales. La web es otro cliente de la misma API. `Backend/` es el servicio compartido que autentica, aplica roles y confirma los cambios remotos; su base de producción documentada es PostgreSQL, no Room ni Supabase.

## Actores y nombres de rol

| Nombre visible                  | Valor de backend | Uso real                                                                                                   |
| ------------------------------- | ---------------- | ---------------------------------------------------------------------------------------------------------- |
| Docente/coordinador             | `DOCENTE`        | Gestiona sus proyectos y eventos; puede recibir en los propios.                                            |
| Estudiante/voluntario/recepción | `VOLUNTARIO`     | Consulta y registra recepción autorizada. `ESTUDIANTE` permanece como compatibilidad en algunos endpoints. |
| Participante                    | `PARTICIPANTE`   | Se inscribe, muestra su QR y responde encuesta tras presencia.                                             |
| Administrador                   | `ADMIN`          | Gestiona recursos sin la restricción de responsable.                                                       |

Los grupos Cognito se normalizan en el backend. Una cuenta puede tener varios roles; la interfaz combina capacidades, pero la autorización final es remota.

## Acceso y alta de cuentas

No existe acceso de invitado: una persona sin cuenta en Cognito no puede completar
el login ni obtener una sesión válida. Una cuenta autenticada cuyo token no contiene
grupos reconocidos recibe `PARTICIPANTE` por defecto; no necesita una asignación
manual de grupo para ese rol básico. Esta regla no concede funciones de docente,
recepción o administrador. El registro público del backend también asigna
exclusivamente `PARTICIPANTE`.

Que Hosted UI muestre «Registrarse», requiera confirmar correo o presente un
desafío depende del User Pool y del cliente Cognito. La existencia del endpoint
de registro no demuestra que Android tenga un formulario propio de alta ni que
el autorregistro esté habilitado en AWS. Véanse los
[casos de acceso, errores y límites](../docs_2/35-ACCESO-COGNITO-Y-ROLES.md).

## Requerimientos funcionales

- **RF-01:** autenticar por Hosted UI Cognito, restaurar/cerrar sesión y cargar perfil autorizado.
- **RF-02:** consultar proyectos y eventos desde API y caché local.
- **RF-03:** permitir a `DOCENTE`/`ADMIN` crear, editar y eliminar proyectos según propiedad.
- **RF-04:** permitir crear, editar, cancelar o eliminar eventos con reglas de historial y cupos.
- **RF-05:** permitir CRUD local de recintos y copiar sus datos al editor de evento.
- **RF-06:** permitir inscripción de participante, QR personal y consulta de estado.
- **RF-07:** permitir a recepción autorizada leer QR y registrar asistencia con ubicación si existe zona.
- **RF-08:** permitir encuestas de participantes marcados presentes y consulta por responsable.
- **RF-09:** conservar catálogo y determinadas operaciones pendientes; sincronizarlas al recuperar red.

## Requerimientos no funcionales

- **RNF-01:** Android API mínima 24, Jetpack Compose y Material 3.
- **RNF-02:** Bearer access token, almacenamiento de sesión cifrado y validación definitiva en backend.
- **RNF-03:** persistencia Room separada por cuenta y operaciones identificadas con UUID cuando corresponda.
- **RNF-04:** retroalimentación de carga, vacío, error, confirmación o pendiente; no éxito ficticio.
- **RNF-05:** no exponer secretos en `.env`, documentación ni ejemplos.

## Implementado, límites y aceptación

Están implementados los flujos RF-01 a RF-09 en los límites descritos en los documentos siguientes. No están implementados un respaldo local cifrado de Room, QR firmado/rotativo, sincronización universal de todo CRUD ni garantía de operación remota con backend apagado. La excepción de recepción web sin GPS no pertenece a Android.

Se acepta esta entrega si: un rol no autorizado no completa una acción remota; una asistencia pendiente se diferencia de una confirmada; un evento con zona informa/rechaza ubicación según la política del servidor; y un cambio de cuenta no expone la base local de la anterior.

## Frontera del entregable

| Dentro del alcance                                                | Fuera del alcance actual                                            |
| ----------------------------------------------------------------- | ------------------------------------------------------------------- |
| Autenticación Cognito Hosted UI y permisos de negocio del backend | Login de invitado y primer inicio de sesión sin red.                |
| Consulta por API y caché Room por cuenta                          | Catálogo disponible en una instalación nueva sin descarga previa.   |
| Crear proyectos/eventos en cola local y sincronizar dependencias  | Editar/eliminar cualquier recurso remoto sin conexión.              |
| Recintos exclusivamente locales                                   | Sincronizar recintos entre dispositivos o con la web.               |
| QR, geocerca Android, asistencia y encuestas                      | QR firmado/rotativo, biometría y garantía contra copia del QR.      |
| Listados y filtros por estado                                     | Paginación actual, exportación institucional y analítica adicional. |

## Criterios de aceptación verificables

| Requisito     | Comprobación esperada                                                                                                             |
| ------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| RF-01         | Un login válido abre el área privada; una sesión ausente o vencida no restaura otra identidad. Logout invalida el ámbito privado. |
| RF-02 a RF-04 | Consulta y cambios autorizados se reflejan tras confirmación del servidor; un formulario conserva el borrador ante error.         |
| RF-04         | Editar campos ajenos a la fecha no altera su hora; cancelar conserva historial; eliminar se bloquea cuando corresponde.           |
| RF-05         | Un recinto local persiste al reabrir la app y no se presenta como creación remota.                                                |
| RF-06 a RF-08 | Inscripción, presencia y encuesta son pasos distintos; el receptor debe tener permisos y la encuesta requiere presencia.          |
| RF-09         | Sin red se distinguen pendientes de confirmados; al reconectar, proyecto y evento dependiente llegan sin duplicados.              |

La verificación automatizada `:app:check` exige al menos 70 % de líneas en la
suite unitaria local de Android; ese umbral no es una garantía de cobertura total
ni de ausencia de errores. La interfaz debe permitir desplazamiento cuando lo
requieren contenido, teclado o accesibilidad. No se declara un tiempo máximo
universal de consulta de 100 ms ni un SLA que no haya sido medido.

La correspondencia entre vista, rol, código, capturas y trabajo futuro se mantiene
en [VIEWS_AND_BACKLOG.md](../docs_2/VIEWS_AND_BACKLOG.md).
