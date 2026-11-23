# Eventos Gamer

Aplicación web para reunir información de eventos gamer (torneos, convenciones,
LAN parties y lanzamientos). Proyecto de la asignatura **Seguridad y Calidad en
el Desarrollo de Software (ISY2202)**.

```
Navegador ──► Frontend (8080) ──► Backend (8081) ──► MySQL (3306)
              Spring Boot          Spring Boot
              Spring Security      Spring Security + JWT
              Thymeleaf            Spring Data JPA
```

| Carpeta     | Contenido |
|-------------|-----------|
| `frontend/` | Sitio web: Spring Boot, Spring Security y Thymeleaf |
| `backend/`  | API REST: Spring Boot, Spring Security, JWT, Spring Data JPA, MySQL |
| `db/`       | Script de creación e inserción de datos (`gamer_eventos.sql`) |
| `docs/`     | Pasos de ZAP Proxy y lista de URLs del backend para escanear |

---

## Requisitos (Windows 11)

- **Java 17 o superior** (por ejemplo Eclipse Temurin 17). Verifica en PowerShell: `java -version`
- **MySQL 8** o superior y **MySQL Workbench**.
- Conexión a internet la primera vez: el script `mvnw` descarga Maven y las
  dependencias automáticamente. No es necesario instalar Maven.

---

## 1. Base de datos

1. Abre **MySQL Workbench** y conéctate como `root`.
2. *File → Open SQL Script…* y elige `db/gamer_eventos.sql`.
3. Presiona el **rayo** (*Execute*). Al final verás 3 usuarios, 4 eventos,
   2 comentarios de ejemplo y los permisos de `gamer_app`.

El script crea la base `gamer_eventos`, las tablas `usuario`, `evento` y
`comentario`, y un usuario de MySQL solo para la aplicación (`gamer_app`): puede
leer todas las tablas y **solo agregar** comentarios (sin modificar ni borrar).
Se puede ejecutar de nuevo cuando quieras: deja los datos como al inicio.

> Si vienes de la versión anterior, **vuelve a ejecutar el script**: la tabla
> `comentario` es nueva.

## 2. Levantar el backend (puerto 8081)

Abre una ventana de PowerShell:

```powershell
cd <ruta>\gamer-eventos\backend
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started BackendApplication`, abre <http://localhost:8081/eventos>:
debe mostrar los 4 eventos en formato JSON.

No hay que configurar nada más:

- **Contraseña de MySQL:** está en el archivo externo `backend/config/application.properties`
  (fuera del código fuente), que Spring Boot lee automáticamente al ejecutar desde
  la carpeta `backend`. Si cambias la contraseña en el script SQL, cámbiala también ahí.
- **Clave del JWT:** se genera aleatoriamente cada vez que arranca el backend y
  solo existe en memoria. Por eso, si reinicias el backend, debes volver a iniciar sesión.

> Si ejecutas desde un IDE (IntelliJ, VS Code), el directorio de trabajo debe ser
> la carpeta `backend`, para que encuentre `config/application.properties`.

## 3. Levantar el frontend (puerto 8080)

Abre **otra** ventana de PowerShell (el backend debe seguir corriendo):

```powershell
cd <ruta>\gamer-eventos\frontend
.\mvnw.cmd spring-boot:run
```

Abre <http://localhost:8080>.

## Usuarios de prueba

| Usuario    | Contraseña      | Rol   |
|------------|-----------------|-------|
| `admin`    | `Admin-2026`    | ADMIN |
| `jugador1` | `Jugador1-2026` | USER  |
| `jugador2` | `Jugador2-2026` | USER  |

Son credenciales de demostración: no las uses en otros sistemas.

---

## Funcionalidades y rutas

### Frontend

| Ruta              | Acceso  | Descripción |
|-------------------|---------|-------------|
| `/`, `/home`      | Pública | Inicio: próximos eventos, destacados, avisos y acceso al login |
| `/buscar`         | Pública | Búsqueda por nombre, categoría, juego, ciudad y fecha |
| `/eventos/{id}`   | Privada | Detalle del evento, comentarios, valoración promedio y enlaces para compartir |
| `POST /eventos/{id}/comentarios` | Privada | Publica el comentario: texto, estrellas (1 a 5), foto opcional y link de YouTube opcional |
| `/comentarios/{id}/foto` | Privada | Foto de un comentario (el frontend la pide al backend con el token) |
| `/login`          | Pública | Inicio de sesión |

### Backend (API REST)

| Método y ruta        | Acceso            | Descripción |
|----------------------|-------------------|-------------|
| `POST /login`        | Pública           | Recibe `user` y `encryptedPass`; responde JSON con `token`, `username` y `roles` |
| `GET /eventos`       | Pública           | Lista y búsqueda (`nombre`, `categoria`, `juego`, `ciudad`, `fecha=AAAA-MM-DD`) |
| `GET /eventos/{id}`  | Privada (JWT)     | Detalle del evento. Sin token responde 401 |
| `GET /eventos/{id}/comentarios` | Privada (JWT) | Comentarios del evento y valoración promedio |
| `POST /eventos/{id}/comentarios` | Privada (JWT) | `multipart/form-data`: `texto`, `estrellas`, `videoUrl` (opcional), `foto` (opcional). El autor se toma del token. Responde 201, o 400 con `{"error": "..."}` |
| `GET /comentarios/{id}/foto` | Privada (JWT) | Foto del comentario (`image/jpeg` o `image/png`) |
| `GET /actuator/health` | Privada (JWT, rol ADMIN) | Estado de la aplicación. Sin token de ADMIN responde 401/403 |

## Prueba rápida

1. Entra a <http://localhost:8080>: se ven los eventos sin iniciar sesión.
2. Ve a **Buscar** y filtra, por ejemplo, por categoría *Torneo*.
3. Haz clic en **Ver detalle**: te lleva al login.
4. Ingresa con una contraseña incorrecta: aparece "Usuario o contraseña incorrectos".
5. Ingresa con `jugador1`: vuelves directo al detalle del evento.
6. En el detalle, baja a **Comentarios y valoraciones**: escribe un comentario,
   elige las estrellas y, si quieres, agrega una foto o un link de YouTube.
7. Al publicar, el comentario aparece en la lista y el formulario se reemplaza
   por "Ya publicaste tu comentario en este evento" (uno por usuario y evento).
8. **Compartir**: los botones abren WhatsApp, X o Facebook con el enlace del evento.
9. **Cerrar sesión**: vuelves al login con el mensaje de sesión cerrada.

Las fotos quedan en `backend/uploads/fotos/` (fuera del repositorio, ver `.gitignore`),
con un nombre aleatorio generado por el backend. Solo se aceptan archivos que realmente
sean JPG o PNG (se revisa su contenido, no la extensión) de hasta 2 MB.

## Versiones

| Marca en git    | Descripción |
|-----------------|-------------|
| `v1-vulnerable` | Versión analizada en el primer escaneo de ZAP |
| `v2-segura`     | Versión con las correcciones de los hallazgos de ZAP y de la revisión del código |
| `v3-final`      | Entrega de la semana 3 |
| `v4-pre-analisis` | Comentarios, valoraciones, fotos y compartir. Versión analizada con SpotBugs + Find Security Bugs (contiene vulnerabilidades a corregir) |
| `v5-final`      | Correcciones del análisis con SpotBugs: inyección SQL, path traversal en las fotos y limpieza de datos en logs y redirecciones |

Para ver las diferencias entre dos versiones: `git diff v1-vulnerable v2-segura`

---

## Imágenes

Las imágenes están en `frontend/src/main/resources/static/img/`. Para usar las
tuyas, reemplaza los archivos **con el mismo nombre** (no hay que tocar código):

| Archivo                                  | Uso                  | Tamaño sugerido |
|------------------------------------------|----------------------|-----------------|
| `evento-1.jpg` … `evento-4.jpg`          | Imagen de cada evento | 800 × 450 (16:9) |
| `auspiciador-1.jpg`, `auspiciador-2.jpg` | Avisos del inicio    | 728 × 90        |

Recomendación: menos de 300 KB por imagen. Reinicia el frontend después de cambiarlas.

---

## Problemas comunes

| Mensaje | Solución |
|---------|----------|
| `Could not resolve placeholder 'DB_PASSWORD'` | El backend no encontró `config/application.properties`: ejecútalo desde la carpeta `backend`. |
| `Access denied for user 'gamer_app'@'localhost'` | La contraseña de `backend/config/application.properties` no coincide con la del script SQL. Corrígela y vuelve a ejecutar el script. |
| `Port 8080 was already in use` | Otro programa usa el puerto (por ejemplo ZAP). Ver `docs/ZAP.md`. |
| `Schema-validation: wrong column type` | Avísame el mensaje completo (diferencia entre la tabla y el código). |
| `JAVA_HOME not found` | Instala Java 17 y verifica `java -version`. |
| "El servicio no está disponible" al iniciar sesión | Revisa que el backend esté corriendo en la otra ventana. |
| "Tu sesión expiró" | Se reinició el backend o pasaron 60 minutos: vuelve a iniciar sesión. |
