# API consumida por Android

Fuente revisada: `Android/.../data/remote/SyncPassApi.kt` y controladores en `Backend/src/main/java/.../controller/`. Todas las rutas de negocio usan Bearer access token, salvo `GET /api/health`. Retrofit declara/adapta las llamadas; OkHttp transporta e inyecta `Authorization`; Gson convierte JSON. Decodificar JWT localmente no valida su firma: esa validación ocurre en Spring Boot con JWKS/issuer y `client_id` permitido.

| Ruta y método | Uso Android | Restricción principal |
|---|---|---|
| `GET /api/auth/me`, `GET /api/usuarios/me`, `GET /api/usuarios/me/qr` | perfil y QR | autenticado; QR requiere participante. |
| `GET/POST/PUT/DELETE /api/proyectos[/{id}]` | catálogo y gestión | lectura autenticada; mutación docente/ADMIN y propiedad. |
| `GET/POST/PUT/DELETE /api/eventos[/{id}]` | catálogo y gestión | lectura autenticada; mutación responsable/ADMIN. |
| `POST /api/eventos/inscribirse` | inscripción | participante/compatibilidad estudiante. |
| `GET /api/eventos/{id}/asistentes` | lista | recepción autorizada. |
| `POST /api/eventos/{id}/asistencias/escanear` | recepción QR | voluntario, docente responsable o ADMIN. |
| `GET/PUT /api/eventos/{id}/asistencias/me` | consulta propia | GET participante; PUT está denegado. |
| `PUT /api/eventos/{id}/encuestas/me`, `GET /api/eventos/{id}/encuestas` | respuesta/consulta | participante presente; responsable/ADMIN. |
| `GET /api/sync/capabilities`, `POST /api/sync/asistencias`, `POST /api/sync/encuestas` | capacidades y lotes disponibles | roles según tipo. |

Los cuerpos reales están modelados en `ApiModels.kt`: `ProyectoRequest`, `EventoRequest`, `InscribirseRequest`, `AsistenciaRequest` y `EncuestaRequest`. Campos requeridos incluyen nombre/fecha del recurso, `proyectoId` para evento, QR para inscripción/escaneo y satisfacción/utilidad para encuesta. Ubicación, `clientUuid` y comentarios son opcionales según operación. Ejemplo ficticio de asistencia: `{"codigoQr":"SYNC_PASS:ASISTENCIA:42:99","clientUuid":"uuid-de-prueba"}`; no use tokens ni datos reales.

Errores relevantes: 400 cuerpo/QR inválido; 401 token ausente, expirado o cliente no permitido; 403 rol/propiedad insuficiente; 404 recurso; 409 historial, cupo o UUID conflictivo; 422 estado, cupo, presencia, ubicación o validación de negocio. API Gateway encamina la entrada, Nginx sirve de proxy en EC2 y Spring Boot autentica/aplica reglas. La especificación OpenAPI/Swagger se consulta en el despliegue del backend cuando esté expuesta; rutas y configuración histórica están en `docs_2/28-ARQUITECTURA-BACKEND-Y-OPENAPI.md`, sin asumir una URL activa.
