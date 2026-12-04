# Sistema visual Android

La interfaz está hecha con Jetpack Compose y Material 3 (`ui/theme/Color.kt`, `Type.kt`, `Theme.kt`), no con Tailwind. Aplica Atomic Design de forma parcial: `ui/components/atoms/SyncPassButton.kt` es un átomo reutilizable que comunica carga y bloquea pulsaciones; `ui/components/molecules/FechaHoraFields.kt` agrupa los campos ya existentes de fecha/hora. `SyncPassApp` define la navegación y los dashboards cambian por capacidades de rol.

El editor de evento separa fecha y hora, muestra formatos guiados y distribuye el formulario en pasos para evitar una pantalla vertical innecesariamente larga. `GestionScreen` agrupa acciones; filtros como `FiltroEstadoEvento` reducen el catálogo. Los códigos públicos se muestran como referencia visible, sin reemplazar el identificador interno.

Las pantallas representan carga, vacío, error, éxito, pendiente y rechazo. ViewModels evitan envíos simultáneos mediante estado de operación; los diálogos conservan el borrador ante error. Las confirmaciones preceden eliminaciones/cancelaciones. El scroll se habilita cuando el contenido, teclado, tamaño de letra, orientación o pantalla lo requiere; no se bloquea solo por preferencia visual.

Los campos y acciones usan etiquetas Compose y foco normal del sistema; la revisión manual de accesibilidad sigue siendo necesaria en dispositivo. Cámara y ubicación se solicitan en tiempo de uso: denegarlas no se oculta como éxito y la pantalla explica el siguiente paso. `QrScannerScreen` libera recursos de cámara al abandonar la composición. La trazabilidad visual y revisiones disponibles están en `docs_2/15-REVISION-VISUAL.md` y `docs_2/26-TEXTO-TECLADO-Y-ROTACION.md`; son evidencia/recomendaciones de sus fechas, no prototipos finales nuevos.

La trazabilidad por vista, rol y archivo real se registra en
[`docs_2/VIEWS_AND_BACKLOG.md`](../docs_2/VIEWS_AND_BACKLOG.md).
El [prototipo Android proporcionado por el equipo en Figma Make](https://www.figma.com/make/XRSBaaciz04hOXFUU4plPC/mockup-app)
es un único enlace desde el que se selecciona la vista deseada. La matriz enlaza
las capturas de la app e indica qué vista equivalente buscar dentro del prototipo;
no exige enlaces por pantalla ni IDs de frames. El acceso de evaluación y el
contraste visual requieren su propia comprobación. Las capturas de
`docs_2/prototypes/android/` son referencias de implementación; no prueban por sí
solas todas las operaciones del backend. El prompt solicita sustituir datos
personales y QR por datos ficticios en el prototipo.

## Responsabilidad de los componentes

| Elemento real                                        | Función visual y límite                                                                                             |
| ---------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------- |
| `ui/theme/Color.kt`, `Type.kt`, `Theme.kt`           | Tema Material 3; colores/tipografía y adaptación. El color dinámico puede variar entre dispositivos.                |
| `ui/components/atoms/SyncPassButton.kt`              | Botón reutilizable; `loading` deshabilita y muestra progreso con el texto «en curso». No decide reglas del backend. |
| `ui/components/molecules/FechaHoraFields.kt`         | Agrupa fecha/hora con formato guiado; conserva la separación de responsabilidades del editor.                       |
| `ui/home/CreateDialogs.kt`                           | Formulario de proyecto reutilizado desde inicio y gestión.                                                          |
| `ui/event/EventoEditorDialog.kt`                     | Formulario de evento en tres pasos, borradores y validación por paso.                                               |
| `ui/components/QrCode.kt`                            | ZXing convierte el contenido recibido en imagen QR; no crea por sí solo la identidad del backend.                   |
| `ui/event/EventLocationDialog.kt`                    | Selección de punto/radio y solicitud de ubicación; presenta el mapa MapLibre.                                       |
| `ui/scanner/QrScannerScreen.kt`                      | Vista de cámara y decodificación ML Kit con ciclo de vida.                                                          |
| `HomeScreen`, `GestionScreen`, `EventoDetalleScreen` | Composición de vistas y emisión de acciones según estado/capacidades.                                               |

Atomic Design se aplica parcialmente mediante átomos y moléculas reales. No se
renombra todo composable como átomo ni se afirma que exista una estructura completa
atoms/molecules/organisms/templates que el código no tiene. «Estilo React» en una
guía significa composición de componentes; SyncPass Android no utiliza React.

## Estado observable y acciones

El ViewModel publica `UiState` y la pantalla lo observa; recibe callbacks como
actualizar, sincronizar, inscribir o guardar. Algunos composables de entrada de
pantalla obtienen el ViewModel mediante Hilt. Eso no equivale a que cada función
visual sea totalmente independiente del ViewModel o construya su repositorio.

`HomeUiState` contiene perfil, listas, filtro, pendientes, rechazados, carga y
mensajes. Un catálogo cacheado puede permanecer visible junto con un error de
actualización: esos estados no se documentan como imposibles ni como datos remotos
recién confirmados. Cambiar el rol cambia las capacidades, no la validación final
que debe realizar la API.

Ejemplo del contrato real del átomo, usado en un formulario con esas variables:

```kotlin
SyncPassButton(
    text = "Guardar",
    loading = guardando,
    enabled = proyectos.isNotEmpty(),
    onClick = { /* Emitir la acción del formulario ya validado. */ }
)
```

## Estados que se deben interpretar por separado

- **Cargando:** comunicar que se está consultando o enviando; impedir envíos repetidos.
- **Vacío:** distinguir una lista realmente vacía de una consulta que falló.
- **Error:** mensaje y siguiente acción; conservar el borrador cuando corresponda.
- **Pendiente:** dato guardado localmente, todavía sujeto a aceptación remota.
- **Rechazado:** operación con motivo que requiere revisar; no confirmar éxito ficticio.
- **Confirmado:** resultado aceptado por la API; no se deduce de haber leído un QR.
- **Sin capacidad:** ocultar o deshabilitar acciones según rol sin sustituir el 403 remoto.

## Teclado, formato, accesibilidad y confirmaciones

Los formularios separan fecha y hora con separadores automáticos. En edición
conservan la precisión del valor original cuando solo cambian otros campos.
El editor usa pasos y los listados usan filtros; el desplazamiento se mantiene
cuando pantalla pequeña, teclado o fuente grande lo requieren.

Eliminar y cancelar presentan confirmaciones con el efecto esperado; el historial
bloquea la eliminación y la cancelación lo conserva. No se garantiza que toda
combinación de tamaño, lector de pantalla o dispositivo ya esté ensayada.
Cámara y ubicación se solicitan en el contexto de uso, con salida o reintento
cuando faltan permisos. La app no evita el control de permisos del sistema.

La matriz enlazada al principio contiene las 24 capturas actuales y distingue
función implementada, falta de captura específica y mejora futura. En Figma se
selecciona la vista desde el único enlace del prototipo; no se necesitan enlaces
individuales por frame. Una captura histórica no acredita todos los estados ni
sustituye probar la operación con la API.
