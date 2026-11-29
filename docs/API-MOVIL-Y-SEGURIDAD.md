# API para la app Android y endurecimiento de seguridad

Cambios sobre `origin/main` (`6ec9dc0`) en la rama `feature/api-movil-android`. Spring sigue siendo la fuente de verdad; la app Android usa las mismas rutas que la web y que el panel Django, con la sesión `JSESSIONID`.

## Reglas de acceso (`SeguridadConfig`)

| Ruta | Antes | Ahora |
|---|---|---|
| `/api/admin/**` | `hasRole("ADMIN")` según la sesión | ADMIN **vigente**: el rol se relee de la base de datos en cada petición (un admin degradado o eliminado pierde acceso de inmediato) |
| `/api/v1/admin/**` (historial) | Público | ADMIN vigente |
| `POST /api/reglas/evaluar` | Público (crea alertas y avisos) | ADMIN vigente |
| `POST /api/alertas/{id}/notificar` | Público (envía push) | ADMIN vigente |
| `PATCH /api/zonas-prioritarias/{id}` | Público | ADMIN vigente (`GET` sigue público) |
| `/api/usuarios/{usuarioId}/**` (ubicación, comparación, favoritas) | Ubicación y comparación aceptaban cualquier id | Dueño de la sesión o ADMIN |
| `/api/preferencias/{usuarioId}/**` | Cualquier id | Dueño de la sesión o ADMIN |
| `/preferencias` (Thymeleaf) | Mostraba `?usuarioId=` de cualquiera | Usuario de la sesión; otro id solo para ADMIN |
| Errores 401/403 | Respuesta vacía de Spring Security | JSON `{"status","error","mensaje"}` |

Además:

- `AuthController`: renueva el id de sesión al iniciar sesión (fijación de sesión) y añade `PUT/DELETE /api/auth/yo/fcm-token` para asociar el token FCM del dispositivo a la cuenta de la sesión (nunca por id en la URL).
- `AdminUsuariosController`: impide quitar el rol al último ADMIN y borra las favoritas antes de eliminar un usuario (antes fallaba por la FK).
- Nuevo `GET /api/admin/roles`.
- `ApiExceptionHandler`: los `ResponseStatusException` (p. ej. login incorrecto) responden `{status,error,mensaje}` con el motivo; antes el cliente solo recibía "Unauthorized".
- `NoticiaEntity.imagen` usa `bytea`: con `blob` el perfil dev (H2 en modo PostgreSQL) no arrancaba sobre una base nueva.
- Nueva auditoría: tabla `auditoria_admin` (Hibernate la crea) y `GET /api/admin/auditoria`. Se registran POST/PUT/PATCH/DELETE administrativos con actor, método, ruta, estado y fecha. No se guardan cuerpos.

## Django

`services.py` reenvía la cookie del administrador al pedir `/api/v1/admin/zonas/{id}/historial` y `/ultimas-lecturas`, porque esas rutas ya no son públicas. Entrar al panel por el SSO (`/cuentas/desde-spring/`) sigue funcionando; un staff local sin sesión ADMIN de Spring verá el aviso de historial no disponible.

## Impacto en la web de usuario

- `ubicacion.js`, `usuario-panel.js` y `preferencias.html` ya envían la cookie (`fetch` del mismo origen), así que siguen funcionando con sesión iniciada. Sin sesión reciben 401.
- `zonas-prioritarias.js` no está incluido en ninguna página, así que proteger el `PATCH` no rompe la interfaz.

## Pruebas

- Prueba de humo con `curl` y con la app en emulador contra este Spring en local (puerto 18081, H2 temporal): 401/403 correctos, dueño vs. ajeno, degradación de rol inmediata, último ADMIN protegido, borrado con favoritas, imagen JPG/PNG/WEBP, auditoría.
- Spring: `mvn test` → 80 pruebas, 0 fallos. Antes, en `origin/main`, 69 pruebas con 7 fallos (las `@WebMvcTest` recibían 403 por CSRF al no cargar la configuración de seguridad). Nuevas: `SeguridadConfigTest` y casos de dueño/ajeno/admin en `UbicacionControllerTest` y `AlertasControllerTest`.
- Django: `manage.py test clima_admin` → 9 pruebas, 0 fallos (3 nuevas de reenvío de cookie).

## Pendiente

- CSRF sigue desactivado en `/api/**`.
- Las credenciales por defecto de `AdminInicialLoader` deben sustituirse con `clima.admin.email`/`clima.admin.password` fuera de desarrollo.
- El envío push automático por zona solo existe en cambios locales sin commit de otra rama.
