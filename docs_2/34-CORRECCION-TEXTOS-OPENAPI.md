# Corrección de textos OpenAPI

Este informe conserva el estado de la candidata de su fecha. La integración,
el despliegue y los ensayos posteriores se registran en
[36-VALIDACION-FUNCIONAL-FINAL.md](36-VALIDACION-FUNCIONAL-FINAL.md).
Los pendientes mencionados más abajo pertenecen a aquella etapa.


Fecha: 4 de diciembre de 2026. Base: `develop` en `5d49080`.

## Alcance

Se corrige la codificación de los textos de `OpenApiConfig`: recepción,
operación, ubicación, datos inválidos y autenticación se publican con sus tildes.
El archivo también normaliza los finales de línea que contenían retornos duplicados.
No cambian rutas, permisos, DTO, migraciones ni reglas de geocerca.

`OpenApiIntegrationTest` comprueba el texto exacto de la descripción y de los
errores 400/401 en el JSON generado. Conserva la comprobación de Bearer JWT,
schemas, rutas reales y rechazo de acceso anónimo a endpoints de negocio.
Swagger público no implica que los datos de negocio sean públicos.

## Comprobaciones

Desde `Backend/`:

```powershell
./gradlew.bat backendCheck
```

Resultado: 92 pruebas sin fallos, incluyendo ocho de PostgreSQL con Testcontainers;
JAR generado. JaCoCo combinado del backend: 913/1.041 líneas (87,70 %) y
356/420 ramas (84,76 %), por encima del umbral de 80 % para ambas métricas.
Esta cobertura no se suma a la cobertura Android.

Se mantienen avisos existentes de APIs de pruebas obsoletas y compatibilidad futura
de Gradle; la tarea finaliza correctamente.

## Publicación pendiente

El resultado corresponde al código candidato local. No afirma que estos textos
ya estén publicados en EC2. Después de fusionar la PR en `develop`, corresponde
generar el JAR integrado, respaldar y desplegar siguiendo
[30-DESPLIEGUE-FINAL-BACKEND.md](30-DESPLIEGUE-FINAL-BACKEND.md).
La comprobación posterior debe consultar `/v3/api-docs` y `/swagger-ui/index.html`
a través de API Gateway y confirmar que los endpoints privados siguen rechazando
solicitudes sin token.
