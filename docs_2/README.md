# Documentación complementaria

Este directorio conserva material que no forma parte de los ocho documentos principales de `docs/`. La documentación principal describe el estado revisado del código; estos archivos aportan operación, evidencias y trazabilidad histórica.

## Índice

- [VIEWS_AND_BACKLOG.md](VIEWS_AND_BACKLOG.md): matriz vigente Android con las 24 capturas, selección de vistas desde un único enlace Figma y separación entre evidencia pendiente y mejoras futuras.

- [caso.md](caso.md): fuente académica del problema; sus metas son objetivos, no resultados medidos.
- `03-ROLES-Y-USO.md`, `04-API-Y-SEGURIDAD.md` y `05-DATOS-Y-EXPERIENCIA.md`: manuales y explicaciones ampliadas que fueron consolidadas en la documentación principal.
- `06-` a `08-`: ejecución, tecnologías, validación, Gitflow y colaboración.
- `09-` a `19-`: decisiones y guías de Hilt, ubicación, geocerca, creación offline, migraciones, integración y códigos públicos.
- `20-` a `29-`: revisiones preintegración, cobertura, despliegue, recepción web, OpenAPI y backend.
- [prompts/](prompts/): prompts disponibles. `02-PROMPT-MEJORADO-POR-IA.md` se identifica como mejora/reconstrucción; no es una transcripción histórica.
- [evidence/](evidence/): resultados y capturas conservados. Son evidencia de su ejecución fechada, no una afirmación de ejecución durante esta reorganización.

Los enlaces de los documentos heredados se mantienen para consulta. Si una guía contradice los ocho documentos de `docs/`, prevalece la documentación principal y se debe contrastar con el código antes de ejecutar cambios.

- [30-DESPLIEGUE-FINAL-BACKEND.md](30-DESPLIEGUE-FINAL-BACKEND.md): actualización de EC2, respaldo, conservación de datos y Swagger público.
- [31-ARQUITECTURA-ANDROID-FINAL.md](31-ARQUITECTURA-ANDROID-FINAL.md): diagnóstico, separación de responsabilidades, retiro de automatización y verificaciones de la entrega final.
- [32-VALIDACION-FINAL-ANDROID.md](32-VALIDACION-FINAL-ANDROID.md): correcciones posteriores a la PR #29, comprobaciones nuevas, cobertura, trazabilidad y límites vigentes.
- [33-CIERRE-MVVM-Y-VALIDACION.md](33-CIERRE-MVVM-Y-VALIDACION.md): contrato de ciclo de cuenta, precisión C4 y comprobaciones de la candidata.
- [35-ACCESO-COGNITO-Y-ROLES.md](35-ACCESO-COGNITO-Y-ROLES.md): cuenta inexistente, rol participante por defecto, registro público, errores de acceso y límites de configuración y pruebas Cognito.

- [34-CORRECCION-TEXTOS-OPENAPI.md](34-CORRECCION-TEXTOS-OPENAPI.md): corrección de codificación y pruebas OpenAPI de la candidata.
- [36-VALIDACION-FUNCIONAL-FINAL.md](36-VALIDACION-FUNCIONAL-FINAL.md): aceptación integrada del APK y EC2, offline, geocerca, roles y resumen revisado de evidencia.
- [37-FIRMA-RELEASE-ANDROID.md](37-FIRMA-RELEASE-ANDROID.md): clave release privada, construcción y verificación de AAB/APK, respaldo y diferencias respecto a debug.
