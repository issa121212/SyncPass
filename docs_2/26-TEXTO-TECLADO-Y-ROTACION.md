# Texto grande, teclado y rotación

## Qué se comprueba

Texto grande significa aumentar el tamaño de las letras desde Android; no es un teclado distinto. Teclado abierto significa comprobar que escribir no oculta las acciones importantes. Rotación significa pasar de vertical a horizontal y comprobar que se conserva el borrador.

La interfaz permite desplazamiento cuando lo exige el teclado o la accesibilidad. Evitar desplazamientos innecesarios no debe impedir llegar a un campo con texto grande.

## Cambios

ProyectoDialog conserva nombre, descripción, área, unidad vecinal, fechas y error mediante rememberSaveable. HomeScreen conserva si está abierto el formulario de proyecto o evento. El borrador sigue siendo estado temporal de interfaz: no crea registros en Room ni envía solicitudes por girar la pantalla.

Antes del cambio se reprodujeron dos fallos: el borrador del proyecto desaparecía al recrear la Activity; al abrirlo desde Home, el diálogo dejaba de mostrarse tras la rotación. El editor de eventos ya conservaba sus campos y su paso mediante rememberSaveable.

## Método

ResponsiveFormsUiTest usa MainActivity con contenido de prueba instalado mediante callbacks de ciclo de vida. Los modelos y acciones son ficticios, sin sesión, repositorios remotos ni escrituras en la API. La rotación cambia requestedOrientation, exige una nueva Activity y comprueba la orientación horizontal real del emulador.

Casos:

- El proyecto conserva nombre y descripción y mantiene Guardar accesible tras girar.
- Home mantiene abierto el editor y conserva el borrador tras girar.
- El evento conserva el paso 2 de 3 y el nombre editado tras girar.
- Con fuente al 150 %, el teclado real aparece, Guardar y Cancelar permanecen visibles y el campo final sigue accesible mediante desplazamiento.

La prueba del teclado verifica una ventana TYPE_INPUT_METHOD mediante UiAutomation. No considera performTextInput por sí solo como prueba de que el teclado esté abierto.

## Entorno y reproducción

Emulador Pixel_10, API 37 (Android 17), instalación separada con -PsyncpassTestInstall=true. No se modifica la app ni la configuración del teléfono físico. Preparar exclusivamente el emulador:

```powershell
adb -s emulator-5556 shell settings put system font_scale 1.5
adb -s emulator-5556 shell settings put secure show_ime_with_hard_keyboard 1
$env:ANDROID_SERIAL = "emulator-5556"
.\Android\gradlew.bat -p Android :app:connectedDebugAndroidTest -PsyncpassTestInstall=true "-Pandroid.testInstrumentationRunnerArguments.class=com.rojas.syncpass.ResponsiveFormsUiTest"
```

Guardar los valores anteriores y restaurarlos al terminar. Si font_scale es menor que 1.5, el caso específico de texto grande se omite explícitamente; los otros tres casos siguen ejecutándose.

## Resultado ejecutado

El 29 de noviembre de 2026 pasaron 20 pruebas instrumentadas: las cuatro nuevas de interfaz y 16 de regresión (Room, migraciones, edición de eventos, inicio, filtro, CRUD local, sesión y ubicación). Cero fallos y cero casos omitidos, con fuente al 150 %.

También pasaron 141 pruebas locales, lintDebug y la verificación de cobertura: 85,38 % de líneas (4269/5000), por encima del mínimo del 70 %. La cobertura corresponde a las pruebas locales; no se suman las instrumentadas. No se cambiaron exclusiones ni el umbral.

Al terminar se devolvió el emulador a fuente al 100 %, se desactivó mostrar teclado con teclado físico y se cerró la instancia de pruebas. La instalación del celular y main no se modificaron.

## Alcance

Estas comprobaciones cubren los formularios de proyectos y eventos indicados, no todas las pantallas ni todas las resoluciones, teclados o escalas posibles. No verifican muerte del proceso, guardado en servidor, mapa, permisos físicos ni el formulario de recintos. Las pruebas instrumentadas se contabilizan por separado de la cobertura de pruebas locales.
