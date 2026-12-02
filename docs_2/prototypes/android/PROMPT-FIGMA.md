# Prototipo SyncPass Android a partir de capturas reales

Usa las 24 imágenes de [`screenshots/`](screenshots/) como referencia principal para reconstruir un prototipo móvil navegable de SyncPass Android. Son capturas reales del emulador Pixel 10 tomadas el 2 de diciembre de 2026, no capturas de la web. La app tenía versión declarada 1.7.0 y `versionCode` 10; no se comprobó una correspondencia exacta de esa instalación con un commit.

Estas imágenes son referencias de una app Android existente, no un prototipo de Figma ya realizado. No demuestran por sí solas todas las operaciones del backend.

## Diseño y componentes

Conserva colores, tipografía, tarjetas, botones, diálogos y jerarquía visual. Reconstruye componentes editables y texto, no imágenes completas como pantallas. Usa Auto Layout, componentes y variantes cuando aporten reutilización. Adapta las capturas de 1080 × 2424 píxeles a un frame móvil equivalente de aproximadamente 411 × 923 unidades lógicas, manteniendo proporciones; no interpretes píxeles como tamaño de fuente en puntos.

Sustituye nombres, correos, códigos públicos, datos de ubicación y QR reales/de prueba por datos ficticios coherentes en el prototipo. No conectes Figma al backend ni solicites credenciales reales. No agregues estadísticas ni funciones que no aparezcan en las referencias.

Evita scroll innecesario y conserva el editor por pasos. Permite desplazamiento cuando lo requieran contenido, teclado o accesibilidad; no ocultes campos ni acciones para forzar que todo entre en una pantalla. El mapa no se capturó por una incompatibilidad gráfica del emulador: representa su contenedor y controles de forma neutra, sin inventar una captura de mapa.

## Recorridos de docente

- Dashboard → Nuevo proyecto → Cancelar o volver al dashboard.
- Dashboard → Administrar proyectos y recintos → Lista de proyectos → Ver detalle → Cerrar.
- Administración → Recintos locales → Nuevo recinto → Cancelar.
- Dashboard → Filtro de estado → Programado → Evento.
- Evento → Lista de asistentes y encuestas recibidas.
- Evento → Gestionar → Editar → Paso 1 (proyecto y datos) → Paso 2 (fecha, hora, cupos y estado) → Paso 3 (recinto, zona y radio).

Gestionar muestra eliminación deshabilitada si existe historial. Cancelar y eliminar son acciones distintas; no representes cancelación como borrado. Representa guardar y cancelar como interacciones del prototipo con datos ficticios.

## Recorridos de participante

- Dashboard de participante → Mi QR → Credencial → Cerrar.
- Lista de actividades: variantes inscrito, asistió y encuesta lista.
- Evento inscrito sin marcación → Mostrar QR para asistencia.
- Evento con presencia confirmada y encuesta pendiente → Formulario de encuesta → Cancelar o envío simulado.
- Evento con encuesta completada → Mensaje de agradecimiento y estado presente.

El formulario real muestra satisfacción y utilidad mediante controles de 1 a 5 y comentario opcional. No se enviaron encuestas ni se registraron asistencias durante las capturas. La imagen del formulario no equivale a una respuesta enviada. No se capturó una nueva inscripción: las actividades programadas revisadas ya estaban inscritas para esa cuenta. Si esa vista se necesita, déjala pendiente o reconstruyela solo tras contrastarla con código y márcala como reconstrucción.

## Recorridos de estudiante/voluntario

- Dashboard de estudiante con etiqueta Voluntario / Recepción, sin acciones para crear proyectos o eventos.
- Actividad → Lista de asistentes → Escanear QR de participante.
- Escáner con cámara y texto de orientación → Volver al evento.

La cámara muestra una escena virtual del emulador, no una fotografía de un recinto real. Reconstruye el contenedor de cámara y sus controles con un fondo neutro de demostración. No conviertas la escena en un QR válido ni la conectes a una operación real.

Crea tres recorridos diferenciados: docente, participante y estudiante/voluntario. Un selector de rol en Figma es solo una herramienta de demostración, no un mecanismo real de permisos. No uses la excepción de recepción web sin GPS para representar la validación Android. Incluye una página separada de referencias y una lista de vistas pendientes, identificando como reconstrucción cualquier pantalla sin captura.
