# Sistema visual Android

La interfaz está hecha con Jetpack Compose y Material 3 (`ui/theme/Color.kt`, `Type.kt`, `Theme.kt`), no con Tailwind ni Atomic Design. Componentes compartidos incluyen `AuthCard`, `FechaCampo`, `CodigoPublicoLabel` y `QrCode`. `SyncPassApp` define la navegación y los dashboards cambian por capacidades de rol.

El editor de evento separa fecha y hora, muestra formatos guiados y distribuye el formulario en pasos para evitar una pantalla vertical innecesariamente larga. `GestionScreen` agrupa acciones; filtros como `FiltroEstadoEvento` reducen el catálogo. Los códigos públicos se muestran como referencia visible, sin reemplazar el identificador interno.

Las pantallas representan carga, vacío, error, éxito, pendiente y rechazo. ViewModels evitan envíos simultáneos mediante estado de operación; los diálogos conservan el borrador ante error. Las confirmaciones preceden eliminaciones/cancelaciones. El scroll se habilita cuando el contenido, teclado, tamaño de letra, orientación o pantalla lo requiere; no se bloquea solo por preferencia visual.

Los campos y acciones usan etiquetas Compose y foco normal del sistema; la revisión manual de accesibilidad sigue siendo necesaria en dispositivo. Cámara y ubicación se solicitan en tiempo de uso: denegarlas no se oculta como éxito y la pantalla explica el siguiente paso. `QrScannerScreen` libera recursos de cámara al abandonar la composición. La trazabilidad visual y revisiones disponibles están en `docs_2/15-REVISION-VISUAL.md` y `docs_2/26-TEXTO-TECLADO-Y-ROTACION.md`; son evidencia/recomendaciones de sus fechas, no prototipos finales nuevos.
