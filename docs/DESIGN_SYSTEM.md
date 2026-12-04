# Sistema visual Android

La interfaz está hecha con Jetpack Compose y Material 3 (`ui/theme/Color.kt`, `Type.kt`, `Theme.kt`), no con Tailwind. Aplica Atomic Design de forma parcial: `ui/components/atoms/SyncPassButton.kt` es un átomo reutilizable que comunica carga y bloquea pulsaciones; `ui/components/molecules/FechaHoraFields.kt` agrupa los campos ya existentes de fecha/hora. `SyncPassApp` define la navegación y los dashboards cambian por capacidades de rol.

El editor de evento separa fecha y hora, muestra formatos guiados y distribuye el formulario en pasos para evitar una pantalla vertical innecesariamente larga. `GestionScreen` agrupa acciones; filtros como `FiltroEstadoEvento` reducen el catálogo. Los códigos públicos se muestran como referencia visible, sin reemplazar el identificador interno.

Las pantallas representan carga, vacío, error, éxito, pendiente y rechazo. ViewModels evitan envíos simultáneos mediante estado de operación; los diálogos conservan el borrador ante error. Las confirmaciones preceden eliminaciones/cancelaciones. El scroll se habilita cuando el contenido, teclado, tamaño de letra, orientación o pantalla lo requiere; no se bloquea solo por preferencia visual.

Los campos y acciones usan etiquetas Compose y foco normal del sistema; la revisión manual de accesibilidad sigue siendo necesaria en dispositivo. Cámara y ubicación se solicitan en tiempo de uso: denegarlas no se oculta como éxito y la pantalla explica el siguiente paso. `QrScannerScreen` libera recursos de cámara al abandonar la composición. La trazabilidad visual y revisiones disponibles están en `docs_2/15-REVISION-VISUAL.md` y `docs_2/26-TEXTO-TECLADO-Y-ROTACION.md`; son evidencia/recomendaciones de sus fechas, no prototipos finales nuevos.

La trazabilidad por vista, rol y archivo real se registra en
[`docs_2/32-VALIDACION-FINAL-ANDROID.md`](../docs_2/32-VALIDACION-FINAL-ANDROID.md).
El [prototipo Android proporcionado por el equipo en Figma Make](https://www.figma.com/make/XRSBaaciz04hOXFUU4plPC/mockup-app)
queda enlazado como referencia; están pendientes su acceso de evaluación y el
contraste de pantallas con la implementación. El enlace al archivo de diseño
editable no se recibió por separado. Las capturas de `docs_2/prototypes/android/`
son referencias reales y el prompt solicita sustituir datos personales y QR
por datos ficticios en el prototipo.
