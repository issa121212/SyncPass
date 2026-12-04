# Casos de uso y flujos

Cada caso distingue efecto local de confirmación remota. Una operación pendiente no es un resultado definitivo.

## UC-01 — Iniciar/cerrar sesión

**Actor:** cualquier persona con cuenta Cognito. **Objetivo:** acceder con su identidad. **Precondición:** configuración Cognito válida. **Flujo:** `LoginScreen` abre Hosted UI; el callback entrega el resultado de autenticación y `SessionViewModel` guarda la sesión mediante `SessionPort` e inicia el ámbito privado de la cuenta. `HomeViewModel` solicita `refrescar()` y la interfaz presenta las capacidades del perfil. Cerrar sesión limpia tokens y el componente de cuenta. **Alternativas:** callback inválido, expiración o 401 requieren iniciar sesión. **Conexión:** necesaria para Cognito y actualización; catálogo previo puede seguir visible solo dentro de su cuenta. **Efectos:** sesión cifrada y caché Room por `issuer/sub`.

| Caso alternativo                                               | Resultado y siguiente paso                                                                                                                                                              |
| -------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| No tiene cuenta en Cognito                                     | No completa el login. Debe obtener una cuenta mediante el procedimiento de alta habilitado para el entorno. No se crea una sesión de invitado.                                          |
| Contraseña incorrecta o acceso rechazado                       | Cognito informa el rechazo; la persona revisa sus credenciales o usa la recuperación disponible. El texto exacto depende del proveedor.                                                 |
| Cuenta pendiente de confirmación o desafío                     | Completa el procedimiento de Cognito. Crear una cuenta no equivale a estar autenticado ni elimina sus requisitos de confirmación.                                                       |
| Cuenta válida sin grupo reconocido                             | El backend asigna `PARTICIPANTE`; no obtiene funciones de recepción ni gestión.                                                                                                         |
| Cuenta válida con grupo docente, estudiante/voluntario o ADMIN | Se aplican las capacidades normalizadas y las restricciones de responsable correspondientes.                                                                                            |
| Identidad válida aún no registrada en PostgreSQL               | El backend sincroniza el perfil por `issuer/sub`. Un conflicto de vinculación no se resuelve sobrescribiendo otra cuenta por correo.                                                    |
| Token ausente, inválido o expirado en la API                   | 401; debe recuperar una sesión válida. Tener una fila local o conocer un ID no sustituye la autenticación.                                                                              |
| Sesión válida sin permiso para una acción                      | 403 por rol o propiedad. Repetir el login no concede automáticamente el permiso faltante.                                                                                               |
| Sin conexión al intentar el primer login                       | No puede completar Cognito. La caché de una sesión anterior no sirve para crear una identidad nueva.                                                                                    |
| Cognito responde, pero el backend no está disponible           | El login y la carga del perfil son pasos distintos. La app no puede confirmar operaciones remotas; solo dispone de datos y operaciones locales compatibles, si existen para esa cuenta. |

El registro público del backend crea participantes; no es un selector libre de
roles. Android utiliza Hosted UI y no presenta en este flujo un formulario nativo
que envíe contraseñas al backend. La disponibilidad de autorregistro y recuperación
en Hosted UI debe comprobarse en el entorno, según se explica en
[Acceso Cognito y roles](../docs_2/35-ACCESO-COGNITO-Y-ROLES.md).

## UC-02 — Dashboard y gestión de proyectos

**Actor:** docente o ADMIN para gestión; demás roles según su capacidad de consulta.
**Precondición:** sesión válida y perfil disponible; red para confirmar cambios remotos.

1. `HomeViewModel` observa perfil, proyectos, eventos y cola desde contratos de dominio.
2. `HomeScreen` presenta las acciones según `HomeUiState`; las cuentas multirrol combinan capacidades.
3. El docente abre el formulario de proyecto y completa campos válidos.
4. La creación se guarda localmente y se intenta sincronizar. La edición remota exige red.
5. La respuesta del servidor actualiza Room y la pantalla representa el resultado.

**Alternativas:** sin perfil descargado no se habilita creación offline; sin permisos
el servidor rechaza; si tiene eventos no se elimina el proyecto. El formulario
conserva el borrador ante error. No se confunde un proyecto local pendiente con
uno confirmado por API. Al leer tras un fallo se conserva el catálogo previo.

## UC-03 — Crear, editar, cancelar o eliminar evento

**Actor:** docente responsable o ADMIN. **Precondición:** proyecto disponible y
permiso de gestión; la creación puede depender de un proyecto local pendiente.

1. Selecciona proyecto y nombre en el primer paso del editor compartido.
2. Introduce fecha, hora y cupos; en edición puede modificar el estado.
3. Define recinto/dirección y, opcionalmente, zona y radio.
4. Guardar bloquea el envío simultáneo y conserva el borrador si falla.
5. Una creación queda local/pendiente hasta confirmación; editar/eliminar remotos
   requieren red e identificadores ya confirmados.

**Alternativas:** fecha inválida, coordenadas incompletas o cupo incompatible impiden
continuar. Editar otros campos conserva los segundos de la fecha original cuando
fecha/hora visibles no cambian. Eliminar exige confirmación y puede bloquearse por
historial o pendientes locales. Cancelar exige confirmación y conserva historial.
No se borra primero en Room un evento remoto cuya eliminación no confirmó la API.

## UC-04 — QR y asistencia

**Actores:** participante y receptor autorizado (voluntario, docente responsable o
ADMIN). **Precondición:** evento confirmado que admita asistencia y sesión del receptor.

1. El participante presenta su QR personal o la credencial de asistencia del evento.
2. Recepción selecciona el evento y abre la cámara, con su permiso correspondiente.
3. CameraX entrega imágenes y ML Kit decodifica; el ViewModel coordina la captura.
4. Para evento con zona, obtiene ubicación, precisión y tiempo; puede informar un
   error local antes de enviar la captura.
5. La captura durable se guarda en Room con UUID y se envía mediante el repositorio.
6. Solo la confirmación del servidor acredita presencia. El escaneo puede crear la
   inscripción si no existía y hay cupo.

**Alternativas:** cámara denegada, QR inválido/de otro evento, automarcación, evento
cerrado, cupo agotado o permiso insuficiente se informan sin declarar éxito.
Ubicación ausente, antigua, imprecisa o fuera de zona impide la captura válida
según la política. Sin red, una captura admisible puede permanecer pendiente.
Salir libera los recursos de cámara. Repetir una asistencia ya confirmada no se
usa como prueba de una captura geográfica nueva.

## UC-05 — Encuesta y consulta

**Actores:** participante presente y docente responsable/ADMIN para consultar.
**Precondición:** presencia confirmada para la respuesta; autorización del evento
para ver las respuestas de otras personas.

1. El participante introduce satisfacción y utilidad entre 1 y 5 y comentario opcional.
2. El repositorio encola la operación, marca el estado local e intenta sincronizar.
3. El backend vuelve a comprobar presencia y titularidad y guarda/actualiza la respuesta.
4. El docente actualiza la consulta y ve puntuaciones y comentarios disponibles.

**Alternativas:** sin red queda pendiente; un rechazo definitivo se muestra y no
se reintenta indefinidamente. Las marcas locales de encuesta/inscripción pueden
ser optimistas; deben leerse junto con los pendientes y rechazados, no como prueba
independiente de confirmación remota. El rol de recepción no obtiene por escanear
el permiso de consultar todas las encuestas. No hay estadísticas/exportaciones
adicionales que la API y la pantalla no implementen.

## UC-06 — Sin conexión, recuperación e idempotencia

**Actor:** cuenta con sesión vigente y perfil/catálogo descargados.
**Objetivo:** conservar trabajo compatible sin confundirlo con éxito remoto.

1. La creación de proyecto/evento se guarda con UUID e ID local negativo en una transacción Room.
2. El evento puede referenciar el proyecto local pendiente; su código público todavía no existe.
3. La sincronización consulta capacidades del backend antes de enviar creaciones.
4. Procesa proyectos antes que eventos, reemplaza IDs locales y reasigna dependientes.
5. Procesa después inscripción, asistencia y encuesta; conserva UUID al reintentar.
6. Una confirmación actualiza la base local; una caída de red conserva pendientes.

**Alternativas:** API sin soporte idempotente conserva las creaciones; 401/identidad
inválida conserva la cola para recuperar sesión; errores permanentes marcan rechazo.
No se puede inscribir ni escanear un evento cuyo ID aún sea local. Editar/eliminar
recursos remotos no tiene cola offline universal. WorkManager está condicionado
por red, batería, planificación Android y sesión; no promete sincronización instantánea.
Cognito puede autenticar aunque EC2 esté caído, pero eso no confirma perfil ni datos
remotos. Sin red tampoco se completa un login Cognito nuevo.

## UC-07 — Recintos locales y selección de zona

**Actor:** cuenta con acceso a gestión. **Precondición:** sesión y base de su cuenta.

1. Abre Recintos y crea, edita o elimina un recinto mediante `RecintoDao` y su repositorio.
2. Los datos permanecen locales; no se llama a un endpoint de recintos.
3. En el editor de evento puede copiar un recinto o abrir el mapa MapLibre.
4. Selecciona un punto o solicita «Usar mi ubicación», revisa precisión/radio y confirma la zona.

**Alternativas:** permiso denegado o proveedor sin ubicación no se presenta como
posición comprobada; puede elegir manualmente un punto. El mapa necesita su
cartografía para representar el fondo y no se declara una descarga universal de
mapas offline. El recinto local no se convierte en una entidad remota compartida.

## Recorrido completo y correspondencia visual

Docente crea proyecto/evento → participante se inscribe/presenta QR → voluntario
o docente responsable confirma asistencia → participante responde → docente consulta.
Los cambios compartidos terminan sujetos a la API, aunque parte del trabajo se
conserve primero en Room. Para comparar cada vista con Figma y sus capturas,
consultar [VIEWS_AND_BACKLOG.md](../docs_2/VIEWS_AND_BACKLOG.md).
