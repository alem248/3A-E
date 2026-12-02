# Despliegue de Clima Zona Costera en un servidor Windows

Esta guía usa la misma estructura del proyecto: `clima-spring` (backend), `admin-django` (panel) y `db` (base de datos en Docker).

Ruta de ejemplo en el servidor: `C:\clima\`

## 1. Requisitos
- Windows 10/11 o Windows Server 2019 o superior.
- Docker Desktop con Docker Compose, configurado para iniciar con Windows.
- Java 17 o superior (JDK).
- Maven.
- Python 3.11 o superior.
- NSSM (Non-Sucking Service Manager), para ejecutar los servicios en segundo plano.
- Caddy, como proxy inverso con HTTPS automático.
- Un dominio apuntando a la IP pública del servidor.

## 2. Copiar el proyecto
Copia el repositorio a `C:\clima\` y verifica la estructura:

```powershell
cd C:\clima
dir
```

Debes ver las carpetas `clima-spring`, `admin-django` y `docs`.

## 3. Base de datos (PostgreSQL + PostGIS)
Desde `C:\clima`:

```powershell
docker compose -f clima-spring\db\docker-compose.yml up -d
```

Verifica que el contenedor esté activo:

```powershell
docker ps
```

El puerto 5434 solo debe ser accesible desde el propio servidor.

## 4. Credenciales
El perfil `postgres` trae credenciales por defecto en `clima-spring\src\main\resources\application-postgres.properties`. En el servidor, cámbialas sin editar el archivo, usando variables de entorno del sistema:

```powershell
setx SPRING_DATASOURCE_USERNAME "clima"
setx SPRING_DATASOURCE_PASSWORD "<contraseña-segura>"
```

Cambia también la contraseña en `clima-spring\db\docker-compose.yml` para que coincida. Cierra y vuelve a abrir PowerShell después de usar `setx`.

## 5. Backend Spring Boot
Compila el proyecto:

```powershell
cd C:\clima\clima-spring
mvn clean package -DskipTests
```

Ejecuta el JAR con el perfil de PostgreSQL:

```powershell
java -jar target\clima-costero-0.0.1-SNAPSHOT.jar --spring.profiles.active=postgres
```

Verifica que responde, en otra ventana de PowerShell:

```powershell
curl.exe http://localhost:8081/api/zonas
```

## 6. Panel de administración (Django)

```powershell
cd C:\clima\admin-django
py -3 -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
pip install waitress
python manage.py migrate
python manage.py collectstatic --noinput
```

Para producción usamos Waitress en lugar de `runserver`, porque Gunicorn no funciona en Windows:

```powershell
waitress-serve --listen=127.0.0.1:8000 config.wsgi:application
```

## 7. Servicios en segundo plano con NSSM
NSSM permite que Spring y Django se inicien solos con el servidor.

Servicio de Spring:

```powershell
nssm install ClimaSpring "C:\Program Files\Java\jdk-17\bin\java.exe" "-jar" "C:\clima\clima-spring\target\clima-costero-0.0.1-SNAPSHOT.jar" "--spring.profiles.active=postgres"
nssm start ClimaSpring
```

Servicio de Django:

```powershell
nssm install ClimaAdmin "C:\clima\admin-django\venv\Scripts\python.exe" "-m" "waitress" "--listen=127.0.0.1:8000" "config.wsgi:application"
nssm set ClimaAdmin AppDirectory "C:\clima\admin-django"
nssm start ClimaAdmin
```

Ajusta la ruta de `java.exe` a la versión de JDK que tengas instalada.

## 8. HTTPS con Caddy
Crea el archivo `C:\caddy\Caddyfile`:

```
tu-dominio.example {
    handle /admin/* {
        reverse_proxy 127.0.0.1:8000
    }
    handle {
        reverse_proxy 127.0.0.1:8081
    }
}
```

Inicia Caddy desde esa carpeta:

```powershell
cd C:\caddy
caddy run
```

Caddy obtiene y renueva el certificado HTTPS automáticamente. Para que funcione, los puertos 80 y 443 del servidor deben estar abiertos en el router y en el firewall de Windows.

[VERIFICAR: si el panel de Django necesita un prefijo `/admin/` en sus rutas. Si no carga, ajusta el `handle` del Caddyfile.]

## 9. App Android
Compila la versión de producción apuntando al servidor HTTPS:

```powershell
.\gradlew.bat :app:assembleRelease -PAPI_BASE_URL=https://tu-dominio.example/
```

## 10. Verificación
- `docker ps` muestra `clima-postgis` activo.
- `https://tu-dominio.example/api/zonas` devuelve JSON.
- El panel carga en `https://tu-dominio.example/admin/`.
- La app Android conecta con el servidor.
- Tras reiniciar el equipo, los servicios `ClimaSpring` y `ClimaAdmin` siguen activos.

## 11. Pendientes de seguridad
- Cambiar todas las contraseñas de ejemplo.
- Revisar la protección CSRF para `/api/**`.
- Cerrar en el firewall los puertos 8000, 8081 y 5434 hacia internet. Solo deben quedar abiertos el 80 y el 443.