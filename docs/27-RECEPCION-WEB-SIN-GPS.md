# Recepción web sin comprobación geográfica

Cambio preparado el 1 de diciembre de 2026 en feature/recepcion-web-sin-gps. No desplegado en EC2 por esta tarea.

AttendanceLocationPolicy admite una lista explícita de OAuth App Clients para recepción sin GPS. Se usa client_id del access token ya autenticado por Resource Server, nunca Origin, User-Agent ni un campo WEB del cuerpo. Los servicios conservan comprobaciones de rol, responsable, QR, titular, estado, cupo y UUID.

## Configuración optativa

- ATTENDANCE_GEO_MODE conserva ENFORCE donde corresponda.
- ATTENDANCE_WEB_CLIENT_IDS: lista separada por comas, vacía por defecto; solo clientes de recepción web.
- AWS_COGNITO_ALLOWED_CLIENT_IDS debe incluir los clientes anteriores.
- AWS_COGNITO_CLIENT_ID identifica el cliente Android y no puede aparecer en la excepción web.

Una configuración que incluya Android o un cliente no permitido falla al iniciar. Sin la nueva variable no se relaja el comportamiento existente. Antes de desplegar, verificar que el cliente Android configurado sea realmente el usado por la APK y que web/Android tengan clientes distintos.

client_id distingue el cliente OAuth, no demuestra que el programa esté ejecutándose físicamente en un navegador. No es attestation del dispositivo. Un usuario autorizado puede utilizar el canal web sin GPS; esa es la excepción de negocio acordada. No se acepta como evidencia de ubicación real del receptor o participante.

## Datos y compatibilidad

Se reutilizan columnas existentes: validacion_geografica = WEB_NO_VERIFICADA y motivo_geografico = PRESENCIA_ASUMIDA_POR_RECEPCION. No se inventan coordenadas, no se modifica el DTO y no se requiere migración de datos. Android conserva VALIDADA o los rechazos ENFORCE. El origen QR sigue indicando mecanismo de captura y no geolocalización verificada.

## Pruebas

WebReceptionPolicyTest comprueba canal autorizado, Android fuera de radio/sin datos/impreciso/antiguo, captura Android válida, ID token, cliente desconocido, contexto sin autenticar, excepción desactivada y configuración insegura. EventoAttendanceTest comprueba persistencia del estado web y que el cliente web no otorgue permiso a participante. SecurityBoundaryIntegrationTest conserva pruebas del límite HTTP.

Desde la raíz:

```powershell
.\Backend\gradlew.bat -p Backend test --tests '*WebReceptionPolicyTest' --tests '*EventoAttendanceTest' --tests '*SecurityBoundaryIntegrationTest' bootJar --console=plain
```

No mezclar estos resultados con cobertura Android o React. La activación en EC2 y comprobación con tokens reales de ambos clientes quedan como etapa de despliegue; no se han realizado al preparar el código.
