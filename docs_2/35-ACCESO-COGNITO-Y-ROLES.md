# Casos de acceso Cognito, registro y asignación de roles

Revisión de código: 4 de diciembre de 2026. Base `develop` en `ec995be`.
Este documento describe el comportamiento implementado. No certifica una prueba
real de cada error de Cognito ni cambia la configuración del User Pool.

## Autenticación y autorización son decisiones distintas

Cognito comprueba la identidad y emite los tokens al completar su procedimiento.
Spring Boot verifica el access token y determina los permisos de negocio.
Una fila en PostgreSQL, un QR, un código público o un JWT decodificable no
sustituyen esa verificación. No existe una sesión de invitado en este flujo.

## 1. Persona sin cuenta Cognito

Si intenta ingresar con credenciales que Cognito no acepta, no recibe una sesión
válida para SyncPass. El formulario puede mostrar un mensaje genérico y no debe
usarse su texto para asegurar que un correo existe o no. No se promete un mensaje
literal de error ni un código 401 del backend: el rechazo puede ocurrir antes de
que Android llame a la API.

Debe obtener una cuenta mediante el alta habilitada en el entorno. No se crea
una cuenta solo por escribir el correo en el login y no se accede con datos de
otra cuenta conservados en Room.

## 2. Cuenta creada, pero acceso todavía incompleto

Si Cognito requiere confirmar correo, cambiar contraseña temporal u otro desafío,
la persona debe completar el procedimiento que presente el proveedor.
Un alta aceptada no elimina esos requisitos ni garantiza acceso inmediato.
No se afirma que todos esos desafíos estén habilitados en el User Pool actual.

Una contraseña incorrecta, una cuenta deshabilitada o un código de recuperación
inválido tampoco conceden una sesión por sí mismos. Los detalles de respuesta
dependen del flujo y la configuración de Cognito; no se inventan pantallas nativas
de Android para resolverlos.

## 3. Cuenta válida sin grupo reconocido

Después de verificar el token, `CognitoRoles.normalizeOrDefault()` normaliza
`cognito:groups`. Si el resultado queda vacío, asigna `PARTICIPANTE`.
Esto sucede cuando faltan grupos o cuando todos son desconocidos para SyncPass.
Se aplica en la conversión de autoridades de Spring y en la sincronización del
perfil, por lo que no es solamente una decisión visual de Android.

La consecuencia actual es que una cuenta aceptada por este entorno puede tener
las funciones básicas de participante sin asignación manual de grupo.
No recibe privilegios de docente, recepción o ADMIN. Tampoco se acepta un token
fabricado, expirado, con firma inválida, de otro emisor o de un cliente no permitido.

Si el requisito cambiara a permitir únicamente personas aprobadas manualmente,
habría que modificar esta regla del backend y su aceptación; no bastaría con
ocultar botones en Android. Ese cambio no se realiza en esta documentación.

## 4. Cuenta con uno o varios grupos reconocidos

| Grupo o capacidad | Efecto |
|---|---|
| Docente normalizado a `DOCENTE` | Gestión y recepción en recursos propios, según comprobaciones del backend. |
| Estudiante o voluntario normalizado a `VOLUNTARIO` | Recepción y escaneo autorizados; no obtiene por ello gestión de proyectos/eventos. |
| Participante normalizado a `PARTICIPANTE` | Inscripción, presentación de QR y encuesta tras presencia confirmada. |
| Administrador normalizado a `ADMIN` | Incluye `DOCENTE` y capacidades administrativas según cada endpoint. |
| Varios grupos reconocidos | Combina las capacidades aplicables; no omite las demás reglas del recurso. |

El rol básico por defecto solo se agrega si no queda ningún rol reconocido.
No se añade automáticamente a toda cuenta docente o voluntaria.
Una sesión válida sin permiso para una acción recibe 403 de la API; 401 corresponde
a autenticación no aceptada. Ambos casos se distinguen de un error del formulario
Hosted UI.

## 5. Cuenta válida aún sin perfil en PostgreSQL

La identidad de la API se sincroniza mediante `UsuarioSincronizadoFilter`,
`SesionUsuarioService` y `PerfilUsuarioWriter`. El perfil se busca por `issuer/sub`
y puede crearse al procesar esa identidad ya verificada.
La ausencia inicial de la fila no equivale a ausencia de cuenta Cognito.

Si el correo corresponde a otro perfil, el writer rechaza la vinculación con
conflicto; no sustituye automáticamente la identidad del otro usuario por compartir
correo. La normalización de grupos también actualiza los roles locales del perfil.

## 6. Registro público y asignación de privilegios

`AuthController` expone `POST /api/auth/registro`, con email, password y nombre.
`AuthService` llama al gateway con el conjunto fijo `PARTICIPANTE`.
No se aceptan como elección del usuario los roles docente, voluntario o ADMIN.
El gateway solicita el alta en Cognito y la asignación de ese grupo; su ejecución
requiere que AWS permita esas operaciones y la configuración sea válida.

Los grupos con privilegios deben asignarse por el procedimiento autorizado de
administración en Cognito. El código no presenta una pantalla pública donde una
persona pueda declararse docente o recepcionista.

Hay tres hechos diferentes que no deben confundirse:

1. El backend tiene un contrato público de registro.
2. El User Pool puede tener autorregistro permitido o restringido.
3. Hosted UI puede mostrar u ocultar la opción «Registrarse».

La existencia del primero no demuestra los otros dos. Android utiliza Hosted UI;
este flujo no incluye un formulario nativo propio de registro ni login por
contraseña contra `/api/auth/login`. Ese endpoint alternativo está deshabilitado
por defecto en la aplicación del backend y también depende de los flujos Cognito.

## 7. Expiración, cambio de grupos y recuperación

Un token expirado o rechazado no obtiene `PARTICIPANTE` por defecto: falla antes
la autenticación. Android no conserva refresh token; una sesión expirada requiere
autenticación nueva. La recuperación de contraseña debe seguir el procedimiento
habilitado de Cognito; no es un mecanismo de autorregistro ni de asignación de rol.

Tras modificar grupos se debe obtener un token nuevo para reflejar el cambio.
No se promete que editar un grupo revoque inmediatamente todos los JWT emitidos.
El writer no conserva roles privilegiados que desaparecieron del token que está
procesando; para tokens válidos sin roles reconocidos aplica el rol básico indicado.

## 8. Sin conexión o con backend no disponible

El primer login necesita red y Cognito disponible. Una caché previa no permite
crear una nueva sesión Cognito ni intercambiar identidades.
Una sesión todavía válida puede disponer de datos y operaciones locales compatibles
de su propia cuenta, dentro de los límites de [DATA_FLOW.md](../docs/DATA_FLOW.md).

Cognito y EC2 son servicios distintos: que el login termine no demuestra que el
perfil y el catálogo se hayan actualizado. Si la API está apagada o inaccesible,
no se confirman operaciones remotas y la app muestra el fallo de actualización.
Los recursos locales existentes no acreditan permisos definitivos en el servidor.

## Fuentes y límites de comprobación

- [Normalización de grupos](../Backend/src/main/java/com/duoc/cursos/security/CognitoRoles.java).
- [Autoridades y validación de la API](../Backend/src/main/java/com/duoc/cursos/config/SecurityConfig.java).
- [Sincronización de sesión](../Backend/src/main/java/com/duoc/cursos/service/SesionUsuarioService.java).
- [Perfil por identidad y conflicto de correo](../Backend/src/main/java/com/duoc/cursos/service/PerfilUsuarioWriter.java).
- [Controlador de autenticación](../Backend/src/main/java/com/duoc/cursos/controller/AuthController.java).
- [Registro limitado a participante](../Backend/src/main/java/com/duoc/cursos/service/AuthService.java).
- [Integración Cognito](../Backend/src/main/java/com/duoc/cursos/integration/CognitoAuthGateway.java).

Se contrastaron estos casos con el código. Las pruebas físicas recientes usaron
cuentas existentes de docente, voluntario y participantes. No se creó una cuenta
nueva ni se ensayaron ahora correo inexistente, confirmación, recuperación, MFA o
el cambio real de grupos. No se comprobó en la consola AWS si Hosted UI ofrece
autorregistro. Esas configuraciones y pruebas no se dan por realizadas.
