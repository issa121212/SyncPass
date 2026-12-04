# Cierre de dependencias MVVM y validación de candidata

Este informe conserva el estado de la candidata de su fecha. La integración,
el despliegue y los ensayos posteriores se registran en
[36-VALIDACION-FUNCIONAL-FINAL.md](36-VALIDACION-FUNCIONAL-FINAL.md).
Los pendientes mencionados más abajo pertenecen a aquella etapa.


Fecha: 4 de diciembre de 2026. Base: `develop` en `5d49080`.

## Cambio de arquitectura

`SessionViewModel` recibe `AccountLifecycle`, un contrato de dominio que permite
invalidar los recursos de la cuenta. Ya no importa `di.AccountDependencies`.
Hilt enlaza el contrato con esa implementación en `SessionModule`.
Se conserva el comportamiento de restauración, cambio de cuenta y cierre de sesión.
El dominio no depende de Android, Room, Retrofit ni Hilt.

La revisión de imports de los ViewModels no encontró dependencias de `data/`,
`di/` ni `core/`. Esto comprueba esa frontera concreta; no equivale a certificar
que cualquier cambio futuro conserve la arquitectura.

## Diagramas

Los C1, C2 y C3 están en [ARCHITECTURE.md](../docs/ARCHITECTURE.md).
C2 muestra autenticación web con PKCE y validación JWT del backend.
C3 distingue uso de contratos, realización de interfaces e inyección Hilt.
Los mappers convierten datos; el repositorio solicita la escritura al DAO.
Los tres bloques Mermaid se renderizaron correctamente.

## Verificación local

En `Android/`:

```powershell
./gradlew.bat :app:check :app:assembleDebug :app:compileDebugAndroidTestKotlin
```

Resultado: compilación y lint correctos, 141 pruebas unitarias sin fallos.
JaCoCo local de `:app`: 4.332/5.081 líneas, 85,26 %; ramas 1.643/2.501,
65,69 %. El umbral obligatorio sigue siendo 70 % de líneas.
No se combina esta cifra con pruebas instrumentadas ni con el backend.

## Dispositivo y límites

Se utiliza una instalación separada `com.rojas.syncpass.validation` en Moto g82,
Android 13. Las pruebas de sesión pueden borrar datos ficticios de esa instalación;
no actúan sobre `com.rojas.syncpass`.
La firma de la app personal coincide con la clave debug disponible en este equipo.

La prueba del editor se adapta al botón compartido de Atomic Design: navega al
último paso, inicia un envío, comprueba botones deshabilitados y simula un error
que permite reintentar sin cerrar el formulario.

La suite instrumentada finalizó sin fallos; su XML registró 22 casos con una
omisión: el ensayo de fuente grande requiere un ajuste previo. Ese ensayo se
ejecutó después, de forma individual con `font_scale=1.5`, y pasó. Se restauró
el valor original del teléfono. Se comprobaron rotación real, conservación de
borradores, Room, sesión cifrada, permisos visuales y conexión de salud pública.
Se excluyeron el ensayo offline con backend local especial y la actualización
entre APK antiguos/nuevos, que necesitan preparaciones propias.

La primera ejecución detectó el selector de texto obsoleto descrito arriba;
se corrigió el ensayo. Un reintento sufrió un timeout del plugin Logcat antes de
ejecutar pruebas; la ejecución siguiente con un proceso Gradle nuevo sí terminó.

La instalación de la candidata no acredita el APK final de `develop` integrado.
Tras aprobar y fusionar las PR se debe compilar la base integrada, actualizar EC2
y comprobar en la app los flujos autenticados, cámara, ubicación y sincronización.
No se ha autorizado fusionar a `main` durante esta revisión.
