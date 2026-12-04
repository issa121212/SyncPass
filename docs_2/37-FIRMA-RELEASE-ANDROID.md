# Firma de release de SyncPass Android

## Alcance

Preparación de una clave nueva autorizada por el titular, porque la aplicación
no estaba publicada en Google Play y no disponía de keystore release.
La configuración se integra primero en develop mediante PR y después en main.
Los artefactos de esta rama son candidatos; la entrega definitiva debe
reconstruirse desde el commit final aprobado de main y registrar su hash.

No se publica en Google Play, no se crean tags automáticamente y no se
desinstala la aplicación debug del dispositivo.

## Certificado y clave

- Alias: `upload`.
- Formato: JKS; RSA de 2048 bits, vigencia de 10.000 días.
- Titular: `CN=Isaac Amigo, O=Duoc UC, L=Santiago, ST=Metropolitana de Santiago, C=CL`.
- SHA-256 del certificado:
  `D4:FD:6E:21:C9:4D:F5:30:B8:9B:A0:3B:6A:9A:0C:6B:B7:51:BA:54:E5:A8:A5:1B:D1:12:FE:18:BE:B1:05:2C`.

El certificado identifica la firma de la aplicación. Es independiente de los
JWT de Cognito y de los certificados TLS del backend. La clave privada no
forma parte de este documento ni se publica en GitHub.

Los datos opcionales de correo y teléfono de la guía no se inventaron.
La clave utiliza contraseñas aleatorias distintas para almacén y entrada.

## Configuración privada

Por defecto Gradle lee
`~/.syncpass/signing/upload-keystore.properties`, fuera del repositorio.
Se puede seleccionar otra ruta con `SYNCPASS_SIGNING_PROPERTIES` o la propiedad
Gradle `syncpassSigningProperties` (tiene prioridad).

El archivo privado contiene las propiedades `storeFile`, `storePassword`,
`keyAlias` y `keyPassword`. `storeFile` utiliza una ruta absoluta para que
la clave pueda reutilizarse desde distintos checkouts sin copiarla al repo.

No imprimir contraseñas ni copiarlas a comandos, capturas, documentación o PR.
No publicar el archivo de propiedades ni los caches/configuración local de
Gradle, que también pueden contener material sensible de construcción.
La carpeta privada y su respaldo local tienen permisos restringidos en Windows.
El respaldo en el mismo PC es adicional, no sustituye una copia externa segura.

`.gitignore` excluye claves, keystores, archivos conocidos de credenciales,
directorios keystore y artefactos generados. El código debug no necesita las
credenciales release; release debe fallar si faltan o están incompletas.

## Construcción

Desde `Android/`, con el SDK y JDK compatibles con este proyecto:

```powershell
.\gradlew.bat :app:bundleRelease :app:assembleRelease
.\gradlew.bat :app:assembleDebug
```

La configuración existente de optimización release se conserva.
`applicationId` sigue siendo `com.rojas.syncpass`; no se cambia la versión
automáticamente por configurar la firma. Antes de publicar una actualización
en Google Play debe establecerse un versionCode superior al publicado.

Salidas:

- `Android/app/build/outputs/bundle/release/app-release.aab`.
- `Android/app/build/outputs/apk/release/app-release.apk`.

El APK se construye directamente mediante assembleRelease; no se presenta
como un APK extraído del AAB mediante bundletool. El AAB no se instala
directamente: Google Play o bundletool generan los APK adecuados.

## Verificación

```powershell
jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

Comparar SHA-256 del certificado de ambos artefactos con la huella registrada.
La huella del certificado es distinta del SHA-256 del archivo completo: el
primero identifica la firma; el segundo permite identificar un artefacto exacto.
No usar apksigner para verificar un AAB.

En este JDK, keytool con locale español puede fallar al imprimir detalles con
`MissingFormatArgumentException`. Para verificar se puede añadir
`-J-Duser.language=en -J-Duser.country=US`; no requiere regenerar la clave.

Un certificado de subida autofirmado puede generar avisos de confianza o
ausencia de timestamp en jarsigner. Se deben conservar y distinguir de una
firma inválida; no afirmar una cadena pública de confianza como la de HTTPS.

## Instalación y futura publicación

Una release firmada con esta clave no actualiza la instalación debug firmada
con otra clave. Android rechazará esa sustitución; desinstalar elimina datos
locales. Por eso no se ejecuta como paso automático. Se puede probar en un
emulador limpio sin alterar el teléfono del usuario.

Con Play App Signing, la clave de subida autentica el AAB y Google administra
la clave que firma los APK distribuidos. Antes de publicar se deben revisar
los requisitos vigentes de Play, cuenta, políticas, SDK y permisos; construir
un AAB no garantiza aprobación ni distribución.

Mantener y respaldar esta clave. Una vez publicada la app, no generar otra
como solución a una contraseña olvidada. La recuperación/reset de upload key
depende de Play App Signing y no cambia automáticamente la firma instalada.

## Resultado de la preparación del 4 de diciembre de 2026

- bundleRelease, assembleRelease y assembleDebug: BUILD SUCCESSFUL.
- AAB: jar verified; APK: apksigner verify correcto; certificados coincidentes.
- Debug sin propiedades privadas: correcto.
- Release sin propiedades: rechazado con mensaje explicativo, como se esperaba.
- Reejecución release con configuration cache reutilizada: correcta.
- Se corrigió durante la preparación una referencia al script Gradle en la acción
  de validación: ahora captura solo booleanos, no el script ni las contraseñas.
- Se conservaron advertencias existentes de compilación y avisos esperados del
  certificado autofirmado/sin timestamp; no se presenta como una cadena TLS pública.
- No hubo instalación ni ensayo de ejecución de esta release en el celular.

El [resumen público](evidence/android-signing-20261204.json) contiene hashes y
resultados, sin keystore, contraseñas ni archivos binarios. Los candidatos se
conservan localmente y se reconstruirán desde main tras aprobar esta configuración.
