# Trazabilidad visual y backlog — SyncPass Android

Revisión: 4 de diciembre de 2026. Base documental: `develop` en `39f31ce`.
Esta matriz relaciona vistas de la app, código, capturas y trabajo futuro.
Los diálogos y los estados se documentan como parte de una vista; no se cuentan
como aplicaciones o pantallas independientes solo para aumentar su cantidad.

## Cómo consultar el prototipo

**[Abrir el único prototipo Android en Figma](https://www.figma.com/make/XRSBaaciz04hOXFUU4plPC/mockup-app).**

1. Abre ese enlace.
2. Selecciona dentro del prototipo el rol y la vista que quieras revisar.
3. Busca la vista equivalente indicada en la columna «Vista a seleccionar».
4. Compárala con las capturas enlazadas y con el archivo de implementación.

El mismo enlace sirve para todas las vistas. No se requieren enlaces individuales
por pantalla ni IDs de frames para consultar esta matriz. Los nombres de la columna
orientan por la función de la app; no se presentan como IDs internos de Figma.
El equipo indica que el prototipo permite elegir las vistas. Aquí no se afirma
una nueva inspección automatizada de su navegación ni del acceso del evaluador.

Las capturas se conservan en [prototypes/android/screenshots/](prototypes/android/screenshots/).
Son referencias de la implementación en la fecha de su captura. Su existencia no
prueba por sí sola cada regla del backend ni que toda pantalla esté ya comparada
con Figma. Los datos visibles de una captura son datos de referencia, no un estado
actual garantizado del servidor.

## Matriz de vistas implementadas

«Implementado» significa que la vista o capacidad está en el código revisado.
La última columna aclara qué representa realmente la captura y qué evidencia falta.

| ID     | Vista o función                      | Rol / capacidad                                        | Vista a seleccionar en Figma     | Captura de la app                                                                                                                                                                                                   | Código principal                                                                                                    | Estado y alcance visual                                                                                        |
| ------ | ------------------------------------ | ------------------------------------------------------ | -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| AND-01 | Acceso Cognito                       | Todos                                                  | Inicio de sesión                 | Sin captura específica en el conjunto actual.                                                                                                                                                                       | [LoginScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/login/LoginScreen.kt)                           | Implementado; falta captura específica de login.                                                               |
| AND-02 | Inicio docente                       | DOCENTE / ADMIN según capacidades                      | Dashboard docente                | [01](prototypes/android/screenshots/01-dashboard-docente.png)                                                                                                                                                       | [HomeScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/home/HomeScreen.kt)                              | Implementado; captura docente, no una captura separada de ADMIN.                                               |
| AND-03 | Inicio participante                  | PARTICIPANTE                                           | Dashboard participante           | [15](prototypes/android/screenshots/15-dashboard-participante.png)                                                                                                                                                  | [HomeScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/home/HomeScreen.kt)                              | Implementado.                                                                                                  |
| AND-04 | Inicio de recepción                  | ESTUDIANTE / VOLUNTARIO                                | Dashboard estudiante / recepción | [22](prototypes/android/screenshots/22-dashboard-estudiante-voluntario.png)                                                                                                                                         | [HomeScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/home/HomeScreen.kt)                              | Implementado.                                                                                                  |
| AND-05 | Proyectos: listado y detalle         | DOCENTE / ADMIN autorizado                             | Proyectos y detalle              | [03](prototypes/android/screenshots/03-proyectos.png), [04](prototypes/android/screenshots/04-detalle-proyecto.png)                                                                                                 | [GestionScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/gestion/GestionScreen.kt)                     | Implementado.                                                                                                  |
| AND-06 | Formulario de proyecto               | DOCENTE / ADMIN autorizado                             | Nuevo proyecto                   | [02](prototypes/android/screenshots/02-nuevo-proyecto.png)                                                                                                                                                          | [CreateDialogs.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/home/CreateDialogs.kt)                        | Implementado; referencia visual de creación. La edición requiere su propia evidencia visual.                   |
| AND-07 | Recintos locales: vacío y formulario | Acceso a gestión de recintos                           | Recintos locales y nuevo recinto | [05](prototypes/android/screenshots/05-recintos-locales-vacio.png), [06](prototypes/android/screenshots/06-nuevo-recinto.png)                                                                                       | [GestionScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/gestion/GestionScreen.kt)                     | Implementado con Room; no es un catálogo remoto compartido.                                                    |
| AND-08 | Crear evento: selección y nombre     | DOCENTE / ADMIN autorizado                             | Nuevo evento · paso 1            | [07](prototypes/android/screenshots/07-nuevo-evento-paso-1.png)                                                                                                                                                     | [EventoEditorDialog.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoEditorDialog.kt)             | Implementado; comparte el editor por pasos con la edición.                                                     |
| AND-09 | Editar evento y sus pasos            | DOCENTE / ADMIN autorizado                             | Editar evento · pasos 1, 2 y 3   | [12](prototypes/android/screenshots/12-editar-evento-paso-1.png), [13](prototypes/android/screenshots/13-evento-fecha-hora-cupos-estado.png), [14](prototypes/android/screenshots/14-evento-recinto-zona-radio.png) | [EventoEditorDialog.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoEditorDialog.kt)             | Implementado; valida cupos y conserva fecha/hora al editar otros campos.                                       |
| AND-10 | Fecha, hora, cupos y estado          | DOCENTE / ADMIN autorizado                             | Evento · fecha, hora y cupos     | [13](prototypes/android/screenshots/13-evento-fecha-hora-cupos-estado.png)                                                                                                                                          | [EventoEditorDialog.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoEditorDialog.kt)             | Implementado; separadores y campos de fecha/hora diferenciados.                                                |
| AND-11 | Zona y radio del evento              | DOCENTE / ADMIN autorizado                             | Zona del evento / mapa           | [14](prototypes/android/screenshots/14-evento-recinto-zona-radio.png)                                                                                                                                               | [EventLocationDialog.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventLocationDialog.kt)           | Implementado; la captura 14 muestra el acceso a la zona. Falta una captura del mapa abierto.                   |
| AND-12 | Filtro por estado y catálogo         | Usuarios autenticados                                  | Filtros y eventos programados    | [08](prototypes/android/screenshots/08-filtros-eventos.png), [09](prototypes/android/screenshots/09-eventos-programados.png)                                                                                        | [HomeScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/home/HomeScreen.kt)                              | Implementado; se conservan los listados sin paginación actual.                                                 |
| AND-13 | Detalle y contadores del evento      | Según capacidad de la cuenta                           | Detalle del evento               | [10](prototypes/android/screenshots/10-evento-asistentes-encuestas.png)                                                                                                                                             | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; la información y las acciones dependen del rol.                                                  |
| AND-14 | Gestionar evento con historial       | DOCENTE responsable / ADMIN                            | Gestionar evento                 | [11](prototypes/android/screenshots/11-gestionar-evento-con-historial.png)                                                                                                                                          | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; muestra bloqueo de eliminación con historial. No es una captura del diálogo de confirmación.     |
| AND-15 | Inscrito sin asistencia              | PARTICIPANTE                                           | Actividad inscrita sin marcación | [21](prototypes/android/screenshots/21-inscrito-sin-marcacion.png)                                                                                                                                                  | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; inscripción no equivale a presencia.                                                             |
| AND-16 | Credencial QR                        | PARTICIPANTE                                           | Mi QR                            | [16](prototypes/android/screenshots/16-credencial-qr-participante.png)                                                                                                                                              | [QrCode.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/components/QrCode.kt)                                | Implementado; el QR se presenta a recepción, no confirma asistencia por sí solo.                               |
| AND-17 | Recepción y cámara                   | VOLUNTARIO, docente responsable o ADMIN                | Recepción y escáner              | [23](prototypes/android/screenshots/23-recepcion-lista-asistentes.png), [24](prototypes/android/screenshots/24-escaner-qr-recepcion.png)                                                                            | [AttendanceScannerScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/scanner/AttendanceScannerScreen.kt) | Implementado; Cámara y ubicación tienen validación propia.                                                     |
| AND-18 | Presente con encuesta pendiente      | PARTICIPANTE                                           | Presente / encuesta pendiente    | [18](prototypes/android/screenshots/18-participante-presente-encuesta-pendiente.png)                                                                                                                                | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; requiere presencia confirmada.                                                                   |
| AND-19 | Responder encuesta                   | PARTICIPANTE presente                                  | Formulario de encuesta           | [19](prototypes/android/screenshots/19-formulario-encuesta-participante.png)                                                                                                                                        | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; puntuaciones 1–5 y comentario opcional.                                                          |
| AND-20 | Estados personales y finalización    | PARTICIPANTE                                           | Actividad completada             | [17](prototypes/android/screenshots/17-participante-asistencia-encuesta-completadas.png), [20](prototypes/android/screenshots/20-actividades-estados-personales.png)                                                | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; distingue inscripción, asistencia y encuesta.                                                    |
| AND-21 | Consultar asistentes y encuestas     | Receptor autorizado; encuestas del responsable / ADMIN | Asistentes y encuestas recibidas | [10](prototypes/android/screenshots/10-evento-asistentes-encuestas.png), [23](prototypes/android/screenshots/23-recepcion-lista-asistentes.png)                                                                     | [EventoDetalleScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/event/EventoDetalleScreen.kt)           | Implementado; la lista de asistentes no concede por sí sola consulta de encuestas a recepción.                 |
| AND-22 | Pendientes, rechazo y sincronización | Según operación y sesión                               | Estado de sincronización         | Sin captura específica en el conjunto actual.                                                                                                                                                                       | [HomeScreen.kt](../Android/app/src/main/java/com/rojas/syncpass/ui/home/HomeScreen.kt)                              | Implementado; falta captura específica de cola pendiente y rechazo geográfico en el conjunto visual publicado. |

Las capturas 01–24 están referenciadas en la matriz. Una misma captura puede
servir para varias funciones del mismo formulario, sin convertirse en evidencia
de operaciones que no muestra. ADMIN puede compartir diseño con docente sin que
eso acredite una captura o prueba física específica de ADMIN.

## Flujos y evidencia funcional

- Docente: inicio → proyecto → evento → gestión → asistentes y encuestas.
- Participante: inicio → inscripción → QR → presencia confirmada → encuesta.
- Estudiante/voluntario: inicio → evento → escáner → confirmación o rechazo.
- Offline: proyecto/evento local → estado pendiente → reconexión → sincronización.

El 4 de diciembre se comprobaron con EC2 y dispositivos reales los flujos de
creación, edición conservando fecha/hora, cancelación con historial, bloqueo de
eliminación con historial, eliminación sin historial, inscripción, QR dentro y
fuera de zona como docente y estudiante, encuesta y consulta docente.
También se creó un proyecto y su evento sin red; después se sincronizaron y se
repitió la sincronización sin duplicar los registros. Estas comprobaciones
funcionales no convierten automáticamente las capturas históricas en capturas
de esos ensayos. El [informe de aceptación](36-VALIDACION-FUNCIONAL-FINAL.md)
y su [resumen revisado](evidence/acceptance-20261204/results.json) se incorporan
como evidencia fechada; los archivos brutos permanecen locales.

Las pruebas del rol estudiante confirmaron escaneo autorizado; no demostraron
todas las combinaciones de roles. El rechazo visible fuera de zona puede ocurrir
en Android antes de enviar HTTP; no se describe por sí solo como ensayo directo
del endpoint remoto. La aceptación dentro de zona sí se contrastó en EC2.

## Pendientes de evidencia y comparación visual

Estas tareas no significan que las funciones estén sin desarrollar.

| ID    | Tarea                                                                      | Vistas relacionadas              | Criterio para cerrarla                                                                                                            |
| ----- | -------------------------------------------------------------------------- | -------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| EV-01 | Verificar acceso del evaluador al enlace único y comparar cada recorrido   | AND-01 a AND-22                  | El evaluador puede abrir Figma, seleccionar las vistas y contrastarlas con la matriz; registrar diferencias si existen.           |
| EV-02 | Completar capturas de login, mapa abierto, pendientes y rechazo geográfico | AND-01, AND-11, AND-22           | Referencias legibles con datos ficticios o revisados; sin credenciales, QR reutilizables ni ubicación precisa expuesta.           |
| EV-04 | Ampliar evidencia específica de confirmaciones y variantes compartidas     | AND-06, AND-14 y ADMIN/multirrol | Capturas del estado concreto o indicación explícita de que aún no se capturó; no reutilizar una imagen con una descripción falsa. |

Las verificaciones ya efectuadas de teclado, fuente grande y rotación no se
vuelven a marcar globalmente como pendientes. Sus entornos y límites permanecen
en [26-TEXTO-TECLADO-Y-ROTACION.md](26-TEXTO-TECLADO-Y-ROTACION.md) y
[33-CIERRE-MVVM-Y-VALIDACION.md](33-CIERRE-MVVM-Y-VALIDACION.md).

El informe reciente (EV-03) ya está incorporado: [validación funcional](36-VALIDACION-FUNCIONAL-FINAL.md). No se mantiene como tarea pendiente.

## Backlog futuro propuesto

Estas mejoras todavía no forman parte del entregable ni de sus pruebas aprobadas.
No son compromisos de una siguiente versión: se deben priorizar con el equipo.

| ID    | Mejora                                               | Prioridad propuesta         | Vista relacionada              | Criterio de aceptación futuro                                                                                                                      |
| ----- | ---------------------------------------------------- | --------------------------- | ------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| BF-01 | Paginación o carga progresiva si el volumen lo exige | Condicionada al crecimiento | AND-05, AND-12                 | Medir el catálogo y acordar UX; conservar filtros y estado al navegar. Por ahora se mantienen los listados sin páginas.                            |
| BF-02 | Exportar resultados de encuestas                     | Media                       | AND-21                         | Definir contrato y permisos; exportar solo eventos autorizados y comprobar el contenido con datos controlados.                                     |
| BF-03 | QR firmado y con caducidad                           | Media                       | AND-16, AND-17                 | Acordar el contrato compartido con backend; verificar firma, expiración y rechazo de manipulación sin inventar compatibilidad offline.             |
| BF-04 | Cifrado de la base Room                              | Media                       | Datos locales y sincronización | Diseñar claves, migración y recuperación; verificar conservación de datos y separación por cuenta. Actualmente el cifrado de tokens no cifra Room. |

No se asigna a estas propuestas el estado «prototipado» si no se ha comprobado
que Figma las incluya. Para funcionalidad actual y límites de operación consultar
[alcance](../docs/01_SCOPE_AND_REQUIREMENTS.md),
[casos de uso](../docs/03_USE_CASES_AND_FLOWS.md) y
[flujo de datos](../docs/DATA_FLOW.md).
