# Flujo de datos

## Lectura y actualización remota

Una acción Compose llama al ViewModel, que invoca un contrato de dominio por capacidad. Por ejemplo, `HomeViewModel` usa `HomeRepository`; `SyncPassRepository.refrescar()` llama `api.me()`, proyectos y eventos. Los DTO `ProyectoResponse`/`EventoResponse` se convierten con `toEntity()`, Room los persiste y los `Flow` del DAO actualizan el estado mostrado. La pantalla no consume Retrofit directamente.

Cuando el servidor responde con una creación o edición confirmada, su entidad reemplaza la local. El mapper convierte después `Entity` a modelo de dominio para UI. `toDomain()` solo transforma datos: no crea tablas ni escribe Room.

## Caché, operaciones y sincronización

Room conserva datos descargados, que son caché por cuenta, y colas distintas: `pendientes` para inscripción/asistencia/encuesta y `creaciones` para proyecto/evento offline. No toda la aplicación es offline-first: refrescar, editar/eliminar remotos, autenticarse y confirmar servidor necesitan red. Recintos son exclusivamente locales.

Una creación offline recibe un UUID y un ID local negativo. `OfflineCreations` consulta capacidades, envía primero proyectos y reemplaza su ID por el remoto antes de eventos dependientes. Una captura de asistencia lleva `clientUuid`; reintentarla conserva el UUID. Los códigos públicos son visibles y asignados por servidor, mientras los IDs internos relacionan entidades.

`sincronizar()` serializa con `Mutex`, procesa creaciones, inscripción, asistencia y encuesta. Red/408/429/5xx deja el elemento pendiente; regla definitiva lo marca rechazado y bloquea dependientes de ese evento durante ese intento. Room reaplica marcas locales de inscripción/encuesta al reemplazar catálogo. Los conflictos se muestran; no se resuelven inventando un estado del servidor.

## Cuenta y backend no disponible

`SyncPassDatabase.obtener(context, accountKey)` usa hash de cuenta para nombrar la base y `AccountComponent` crea clientes asociados, evitando que una cuenta lea caché de otra. Si el backend está apagado, solo queda lo ya guardado localmente y las operaciones compatibles; no existe éxito remoto ni sincronización. Al reanudar red, la respuesta del servidor decide la confirmación.

Al cerrar sesión, `SessionViewModel` limpia `SessionPort`, invalida el `ViewModelStoreOwner` privado y `AccountDependencies.clear()` descarta el componente de cuenta. Así los resultados y cachés de una sesión no pasan a la siguiente.
