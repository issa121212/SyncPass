# Pruebas y cobertura del backend

## Objetivo y alcance

La API compartida de Android y SyncPassWeb debe demostrar reglas verificadas y una medición reproducible de cobertura. Este trabajo parte de develop, en la rama `test/backend-cobertura-jacoco`. Configura JaCoCo, ejecuta las cinco pruebas PostgreSQL antes omitidas y agrega escenarios útiles donde faltaba evidencia. No modifica código de producción, contratos, migraciones, datos reales ni EC2.

El backend oficial de este repositorio está en `Backend/`. Las pruebas de Android y React tienen reportes independientes; sus cantidades y porcentajes no se suman a estos resultados.

## Entornos y separación de tareas

| Tarea | Entorno | Qué demuestra |
| --- | --- | --- |
| test | JUnit, Mockito, H2 y MockMvc | Reglas, contratos, seguridad y composición local |
| postgresTest | PostgreSQL 16 en Docker, Flyway y JPA reales; HTTP con MockMvc | Persistencia, migraciones, restricciones y transacciones en PostgreSQL |
| jacocoTestReport | Ejecución de test | Cobertura local, sin atribuir integración PostgreSQL |
| backendCoverageReport | test + postgresTest | Cobertura combinada sobre las mismas clases main |
| backendCheck | Ambas suites, reporte y bootJar | Comprobación completa reproducible; no despliega |

`test` excluye únicamente las clases Postgres*IntegrationTest de esa tarea para que se ejecuten en postgresTest. **No es una exclusión del código de producción del reporte**: el reporte combinado incluye todo sourceSets.main, sin exclusiones manuales de controllers, DTO, modelos, servicios o clases con menor cobertura.

JaCoCo aplica sus filtros normales de bytecode generado, por ejemplo algunos métodos generados de records/Lombok. El porcentaje no representa el total de líneas físicas del repositorio. No se fuerza un mínimo no acordado ni se retiran clases del denominador para alcanzar una cifra.

## PostgreSQL seguro y reproducible

Testcontainers levanta un PostgreSQL desechable, con puerto/credenciales propios y base `syncpass_test`, compartido dentro de la JVM de integración. Las propiedades de pruebas se obtienen de ese contenedor: no se leen `.env`, TEST_POSTGRES_URL ni las credenciales de producción. Las otras aplicaciones o bases PostgreSQL del PC no se utilizan.

Se ejecuta Flyway y Hibernate valida el esquema; no se utiliza create-drop como sustituto de las migraciones PostgreSQL. Las migraciones existentes V1–V6 permanecen intactas. Al finalizar se detiene y elimina el contenedor; se comprobó que no quedaban contenedores de esta ejecución.

El motor Docker debe estar disponible. La suite PostgreSQL ya no tiene condiciones de omisión por variables ausentes ni `disabledWithoutDocker=true`: si falta su entorno, falla. Las cinco pruebas antes omitidas aprobaron contra PostgreSQL real.

Testcontainers se actualiza dentro de la línea 1.x a 1.21.4 para compatibilidad con motores Docker recientes. JaCoCo 0.8.16 se utiliza solo en pruebas/reportes; no se incorpora al proceso Spring Boot desplegado.

## Cómo ejecutarlo

Requisitos: JDK compatible con Gradle, toolchain Java 21, Docker Desktop con motor Linux iniciado y acceso a los repositorios/imágenes en la primera ejecución. No requiere iniciar Learner Lab ni EC2 ni disponer de contraseñas Cognito.

Desde la raíz del repositorio, en PowerShell:

```powershell
docker version
.\Backend\gradlew.bat -p Backend backendCheck --console=plain
```

Para ejecutar todo desde una compilación limpia:

```powershell
.\Backend\gradlew.bat -p Backend clean backendCheck --console=plain
```

Para trabajar sin Docker, limitarse al conjunto local y no presentarlo como una verificación PostgreSQL:

```powershell
.\Backend\gradlew.bat -p Backend test jacocoTestReport --console=plain
```

No configurar una URL de producción para intentar sustituir el contenedor. El helper de pruebas de esta rama utiliza exclusivamente el PostgreSQL desechable.

## Resultados ejecutados

La comprobación completa terminó con BUILD SUCCESSFUL el 2 de diciembre de 2026:

| Conjunto | Pruebas | Aprobadas | Fallos / errores | Omitidas |
| --- | --- | --- | --- | --- |
| Local: JUnit, mocks, H2/MockMvc | 63 | 63 | 0 | 0 |
| Integración PostgreSQL | 8 | 8 | 0 | 0 |
| Total de la ejecución | 71 | 71 | 0 | 0 |

Las 8 PostgreSQL incluyen las cinco anteriores (identidad, CRUD y asistencia) y tres recorridos nuevos de negocio. Reutilizar esos contratos existentes contra otro motor verifica persistencia y migraciones; no se presenta como lógica de negocio nueva ni se cuenta cada petición HTTP como otro test.

### Cobertura combinada JaCoCo

| Contador | Cubierto / total | Porcentaje |
| --- | --- | --- |
| Líneas | 865 / 1.041 | **83,09 %** |
| Ramas | 277 / 420 | **65,95 %** |
| Instrucciones | 4.537 / 5.542 | 81,87 % |
| Métodos | 201 / 267 | 75,28 % |

La medición inicial con las 57 pruebas locales existentes cubría 680 / 1.041 líneas (65,32 %). El denominador de main permanece en 1.041: el incremento no se obtuvo eliminando clases. El conjunto final añade seis pruebas locales y tres PostgreSQL, y ejecuta las cinco antes omitidas.

Los servicios tienen 491 / 532 líneas cubiertas (92,29 %), pero el porcentaje principal se informa sobre **todo main**, no solo sobre ese paquete. Hay caminos pendientes en integración de perfil Cognito, recuperación de errores, configuración y arranque. No se afirma cobertura completa de todas las reglas o de todos los posibles fallos.

## Qué se verificó

- Reglas existentes: tokens, roles, responsable, inscripción distinta de presencia, permisos de recepción, geocerca Android y excepción web, CORS, errores y Swagger.
- PostgreSQL: primera consulta autenticada y usuario sincronizado fuera de una transacción de solo lectura; CRUD con responsable y relaciones; recepción persistida e idempotente.
- Ciclo de evento: cupos inferiores a inscritos rechazados, edición ajena rechazada, cancelación con historial conservado y eliminación de un evento sin historial.
- Encuestas: ausencia de asistencia, presencia pendiente, validación 1–5, creación/actualización de la misma encuesta y consulta protegida para docente/ADMIN.
- Idempotencia: dos peticiones desde un pool de dos hilos con el mismo UUID devuelven el mismo proyecto; cambio de contenido se rechaza y otra cuenta tiene su propio ámbito de UUID.
- Sincronización: un elemento rechazado no impide procesar los posteriores; el resultado informa éxito parcial, preserva metadatos de captura y no expone el detalle interno de la excepción.
- Adaptador de autenticación: atributos/grupos de registro, firma de petición con secreto sintético, desafío que no se presenta como login exitoso, logout y recuperación con rechazo de código propagado. El SDK de AWS está simulado.

## Reportes para mostrar al profesor

Abrir en un navegador los archivos locales generados:

1. `Backend/build/reports/tests/test/index.html`: clases y casos del conjunto local.
2. `Backend/build/reports/tests/postgresTest/index.html`: las ocho pruebas de PostgreSQL, sin omisiones.
3. `Backend/build/reports/jacoco/backend/html/index.html`: paquetes, clases y fuentes anotadas.

En JaCoCo seleccionar un paquete, una clase y luego su archivo fuente. El código ejecutado se muestra en verde, el no ejecutado en rojo y las ramas parciales en amarillo. Esos colores se refieren al bytecode medido, no a una certificación del comportamiento real.

**La primera barra porcentual de JaCoCo corresponde a instrucciones**, no a líneas. Por eso puede mostrar aproximadamente 81 % aunque el contador de líneas sea 865/1.041 (83,09 %). Para explicar ambas medidas utilizar sus contadores y denominadores, sin intercambiarlas.

Los XML se encuentran en `Backend/build/test-results/test/`, `Backend/build/test-results/postgresTest/` y `Backend/build/reports/jacoco/backend/backend.xml`. El CSV combinado está junto al XML. Los informes completos son archivos generados, excluidos de Git; el [resumen versionado](evidence/backend-coverage-tests.json) conserva cifras, alcance y referencias reproducibles.

[Captura del reporte JaCoCo generado](evidence/backend-jacoco-overview.png). La captura es una referencia; el HTML permite entrar a cada clase y verificar el detalle.

### Explicación breve para la presentación

“Separé las pruebas locales de las que necesitan PostgreSQL. Con Docker levanto una base temporal, ejecuto las migraciones reales y compruebo los flujos y permisos sin tocar los datos de EC2. Pasaron 71 pruebas, sin omisiones. JaCoCo midió 83,09 % de líneas y 65,95 % de ramas del backend completo; puedo abrir cada clase y mostrar qué quedó sin ejecutar. Cognito está simulado en estas pruebas, así que lo distingo de un ensayo contra AWS.”

## Límites y lectura honesta

PostgreSQL y sus migraciones sí son reales en la suite de integración. MockMvc ejecuta controllers, filtros, servicios y repositorios dentro del proceso; no representa la red de API Gateway/Nginx. Los JWT y el SDK Cognito son controlados, no credenciales ni firma comprobada contra AWS en vivo.

No se acredita EC2, Vercel, TLS público, carga masiva, concurrencia de muchos usuarios o compatibilidad con todas las versiones de PostgreSQL. El caso concurrente verifica dos peticiones, no es un benchmark. Las ramas de excepciones y algunos adaptadores siguen parcialmente sin cubrir. No se agregaron casos para ejecutar getters o el arranque solo por aumentar cobertura.

Persisten avisos existentes de deprecación de Gradle y algunas APIs Java/Spring; no son fallos de las pruebas. El JAR compila, pero no se sube ni se reinicia ningún servicio en EC2. Los resultados del documento anterior de Swagger quedan como evidencia histórica; esta medición los amplía sin cambiar la API.

Referencias de configuración: [plugin JaCoCo de Gradle](https://docs.gradle.org/current/userguide/jacoco_plugin.html), [versiones JaCoCo](https://www.jacoco.org/jacoco/trunk/doc/changes.html) y [Testcontainers 1.21.4](https://github.com/testcontainers/testcontainers-java/releases/tag/1.21.4).
