# Despliegue final del backend en EC2

Fecha: 3 de diciembre de 2026, America/Santiago.

## Artefacto y procedencia

Se desplegó el backend de `origin/develop`, revisión `d33759aca9e2a42d393cdaa746fea59e8341fce0`, posterior a las PR de organización por capas/OpenAPI y pruebas/cobertura. La versión del manifiesto permanece en **1.6.0**; el número por sí solo no distingue el JAR anterior del definitivo.

SHA256 del JAR desplegado: `d5501ac6e230f5277f630ffa068787f7f54ddb2256419b232df45b82924d9d1e`.

El servidor conserva esa procedencia en `/opt/syncpass/deployment-final.json`. No se cambió main ni se modificó la implementación Java durante este despliegue.

## Comprobación previa

Se ejecutó `Backend/gradlew.bat -p Backend backendCheck --console=plain` desde la revisión indicada: **84 pruebas locales y 8 PostgreSQL aprobadas**, sin omisiones, bootJar y verificación de mínimos aprobados. Docker estaba inicialmente apagado y la primera integración falló por ese motivo; se inició Docker y se repitió la comprobación satisfactoriamente. No se presenta el intento fallido como una ejecución aprobada.

El JAR coincide con el artefacto medido en la evidencia de cobertura: 87,70 % de líneas y 84,76 % de ramas sobre todo main; mínimos automáticos de 80 % para ambos contadores.

Antes de sustituir el binario se compararon las seis migraciones empaquetadas con las del JAR de EC2. El contenido SQL coincide; V1 únicamente difiere en finales de línea. El esquema se mantuvo en V6, sin nuevas migraciones ni Flyway repair.

## Respaldo y conservación de datos

El script `Backend/deploy/ec2/deploy-final-v6.sh` exige esquema V6, verifica SHA256, pausa el acceso Nginx y el servicio, y ejecuta el helper de respaldo. Conserva dump PostgreSQL, JAR anterior, configuración y sumas de comprobación en un directorio privado.

Respaldo de esta ejecución: `/var/backups/syncpass/pre-migrations-20261203T030845-2780`.

Se comprobó el índice del dump con pg_restore; **no se ensayó una restauración de este respaldo**. Se compararon conteos y hashes de todas las filas de las tablas públicas antes y después, incluida la historia Flyway: sin diferencias. No se restauró ni borró la base de producción. Ante fallo el script recupera el JAR y la configuración anteriores sin restaurar automáticamente la base.

## Configuración operativa

- Se conserva `ATTENDANCE_GEO_MODE=ENFORCE`: Android sigue sujeto a geocerca.
- Se configura `ATTENDANCE_WEB_CLIENT_IDS` con el único App Client web comprobado contra la configuración del frontend. Es distinto del cliente Android y pertenece a la lista permitida.
- Se habilita `OPENAPI_PUBLIC=true`: la documentación es pública; las operaciones de negocio mantienen su autenticación y autorización.
- No se cambiaron contraseñas, issuer, lista permitida de clientes, CORS o configuración de la base.

## Documentación pública

- Swagger: https://yw4llkw0lb.execute-api.us-east-1.amazonaws.com/swagger-ui/index.html
- OpenAPI: https://yw4llkw0lb.execute-api.us-east-1.amazonaws.com/v3/api-docs
- Salud: https://yw4llkw0lb.execute-api.us-east-1.amazonaws.com/api/health

La integración previa `ANY /api/{proxy+}` permanece intacta. `publish-openapi-routes.py` crea una integración de documentación hacia el mismo Nginx HTTPS, preservando la ruta de entrada mediante `overwrite:path`, y publica únicamente GET de `/swagger-ui.html`, `/swagger-ui/{proxy+}`, `/v3/api-docs` y `/v3/api-docs/{proxy+}`. La etapa default tiene despliegue automático.

El helper conserva el inventario previo de rutas e integraciones en un archivo privado de EC2. No se abrieron endpoints de negocio mediante estas rutas nuevas.

## Verificación posterior

- Servicios syncpass y nginx activos; actuator local UP.
- Salud pública 200.
- OpenAPI público 200, versión 3.1.0, 23 rutas.
- HTML, configuración e inicializador/bundle de Swagger 200.
- Navegador Chromium: Swagger renderiza 31 operaciones. No se usó Try it out para escribir datos.
- GET eventos y perfil sin token: 401.
- Preflight desde el origen Vercel: 200 con el origen y encabezados esperados.
- Esquema V6 y datos sin diferencias.
- Certificado HTTPS vigente y timer de renovación syncpass-certbot activo; esto no garantiza por sí solo una renovación futura.

[Resultados HTTP](evidence/backend-final-ec2.json) y [captura de Swagger](evidence/swagger-ec2-final.png).

## Límites

No se ejecutó en este despliegue un flujo autenticado completo en Android/web, ni una prueba de carga. Las pruebas locales usan identidades controladas; se distinguen de AWS real. La descripción general de OpenAPI heredada presenta caracteres mal codificados; es un detalle documental pendiente y no se corrigió alterando el artefacto ya aprobado.

El servicio depende de que Learner Lab/EC2 continúen activos. Este procedimiento no publica una release de main ni instala un APK.
