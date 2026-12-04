# Validación funcional del APK y EC2

Fecha: 4 de diciembre de 2026. Código probado: `ec995be57a7e115cd31623bd71ec5be09786f845`
(develop tras PR #32 y #33). La documentación posterior parte de `39f31ce`;
no se afirma que los cambios exclusivamente Markdown generaran otro APK.

## Entorno y método

APK 1.7.0 / versionCode 10 en Moto g82 Android 13 y emulador Android 15.
La instalación del Moto se actualizó conservando datos y con firma coincidente.
Cuentas utilizadas: docente, estudiante/voluntario y dos participantes.
El usuario completó login y escaneos físicos; el agente coordinó formularios y
consultas, comprobó pantallas y realizó verificaciones de base de datos de solo
lectura. No se cambió el resultado mediante escrituras SQL directas.

El backend integrado se desplegó en EC2 con respaldo previo y comparación de todas
las tablas públicas antes/después: no hubo diferencias de datos durante el
reemplazo del JAR. Flyway conservó V6, y Nginx/syncpass quedaron activos.
La geocerca Android permaneció ENFORCE. Swagger, OpenAPI y health devolvieron 200;
proyectos/eventos sin sesión devolvieron 401. CORS conservó Vercel y localhost:5173.

## Casos funcionales comprobados

| Ensayo                                       | Resultado observado                                                                                                 |
| -------------------------------------------- | ------------------------------------------------------------------------------------------------------------------- |
| Crear evento con zona                        | Confirmado en API y visible desde ambos dispositivos.                                                               |
| Inscripción y escaneo docente dentro de zona | Un inscrito y un presente confirmados; participante habilitado para encuesta.                                       |
| Encuesta de participante                     | Se envió una respuesta de prueba 4/5 y 4/5; docente consultó sus valores y comentario.                              |
| Editar evento                                | Nombre actualizado en ambos clientes; conservó 04-12-2026 18:00 y el historial.                                     |
| Eliminar con historial                       | La interfaz mostró Eliminar (tiene historial) deshabilitado. No se intentó burlar la restricción.                   |
| Cancelar con historial                       | Persistió CANCELADO, conservando una inscripción, una asistencia y una encuesta.                                    |
| Crear proyecto/evento sin red                | Dos pendientes y cero rechazos locales; ninguno existía aún en EC2. El evento referenciaba su proyecto local.       |
| Reconectar y sincronizar                     | Dos operaciones sincronizadas; exactamente un proyecto y un evento remoto correctamente vinculados.                 |
| Repetir sincronización                       | Continuó una sola copia de cada recurso, sin duplicados.                                                            |
| Escaneo docente fuera de zona                | Mensaje de acercarse al centro; EC2 conservó cero inscripciones y cero asistencias para ese evento de prueba.       |
| Eliminar sin historial                       | Se confirmó desde Android; EC2 comprobó ausencia del evento y después del proyecto temporal.                        |
| Escaneo estudiante fuera de zona             | Mismo rechazo; los contadores anteriores del evento permanecieron 1/1, sin añadir la asistencia del participante 2. |
| Escaneo estudiante dentro de zona            | El evento pasó de 1/1 a 2/2 inscritos/presentes. La asistencia nueva se guardó en EC2 como VALIDADA, origen QR.     |
| Consulta del participante 2                  | Estado Presente y encuesta habilitada. El estudiante vio los contadores al actualizar.                              |
| Restaurar conectividad                       | Wi-Fi y datos móviles volvieron a su estado original; app en Todo sincronizado.                                     |

Se conservó el evento cancelado y su historial para revisión. Los recursos
creados específicamente para probar offline y eliminación se retiraron desde la
app al terminar. Los contadores de otros eventos se usan como valores iniciales,
no como afirmación de que toda su historia fue creada en esta prueba.

## Evidencia publicable

- [Resumen estructurado revisado](evidence/acceptance-20261204/results.json).
- [Método y alcance del resumen](evidence/acceptance-20261204/README.md).
- [Trazabilidad de vistas y capturas](VIEWS_AND_BACKLOG.md).
- [Pruebas automatizadas de la candidata Android](33-CIERRE-MVVM-Y-VALIDACION.md).
- [Verificación automatizada del backend](34-CORRECCION-TEXTOS-OPENAPI.md).

Los reportes previos registraron 141 pruebas unitarias Android y 85,26 % de líneas,
y 92 pruebas backend con 87,70 % de líneas. Esas métricas corresponden a sus
respectivas suites; no se recalcularon ni sumaron por realizar estos ensayos.
Las comprobaciones del checkout integrado reutilizaron tareas Gradle verificadas
cuando sus entradas no cambiaron; no se presentan como otra ejecución completa.

## Límites y pendientes reales

El rechazo geográfico visible puede ocurrir localmente antes de enviar HTTP;
la ausencia de filas no demuestra por sí sola un ensayo directo del endpoint
rechazando esa petición. La aceptación dentro de zona sí se comprobó en EC2 con
validación geográfica VALIDADA.

No se ensayaron todas las combinaciones de roles, todos los dispositivos ni toda
interrupción posible de red. No se probó ahora alta nueva, confirmación, recuperación,
MFA o cambio real de grupos de Cognito. Tampoco se certifica la navegación Figma
o el acceso con la cuenta del evaluador. Las imágenes históricas de prototipo son
referencias de implementación, no capturas nuevas de cada ensayo descrito aquí.

Chrome mostró pantalla vacía en los emuladores Android 17 usados; con Android 15
Cognito cargó tras completar la configuración inicial de Chrome. Se habilitó el
teclado del PC para ese emulador. No se afirma una causa interna demostrada del
problema ni se modificó AWS para resolverlo.

Este cierre describe develop, EC2 y el APK probado. No acredita por sí solo una
fusión a main, un tag/release ni una versión final firmada de distribución.
