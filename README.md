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
| `backend/config/` | Configuración local con credenciales (fuera de git) y su plantilla `.example` |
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

### Contraseña del usuario `gamer_app` (una sola vez)

El script **no contiene contraseñas**: crea a `gamer_app` **bloqueado**, sin
poder iniciar sesión. La contraseña se define en un solo lugar,
`backend/config/application.properties`, que está fuera de git:

1. Si no existe, copia `backend/config/application.properties.example` como
   `backend/config/application.properties` y escribe la contraseña que elijas.
2. En Workbench, abre una pestaña de consulta nueva, escribe esta línea con
   **la misma contraseña** y ejecútala:

   ```sql
   ALTER USER 'gamer_app'@'localhost' IDENTIFIED BY '<tu clave>' ACCOUNT UNLOCK;
   ```

3. Cierra la pestaña **sin guardar**, para que la clave no quede en un archivo.

Volver a ejecutar `gamer_eventos.sql` no cambia la contraseña. Para cambiarla,
repite los pasos 1 a 3 con la clave nueva.

> **Historial:** hasta la versión `v5-final`, la contraseña de `gamer_app` estaba
> en `backend/config/application.properties` y en el script SQL, y ambos se
> publicaron en git. Esa contraseña se **cambió** y desde la versión `v6` ninguna
> credencial está en el repositorio.

## 2. Levantar el backend (puerto 8081)

Abre una ventana de PowerShell:

```powershell
cd <ruta>\gamer-eventos\backend
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started BackendApplication`, abre <http://localhost:8081/eventos>:
debe mostrar los 4 eventos en formato JSON.

No hay que configurar nada más:

- **Contraseña de MySQL:** está en el archivo local `backend/config/application.properties`
  (fuera de git), que Spring Boot lee automáticamente al ejecutar desde la carpeta
  `backend`. Debe coincidir con la que asignaste a `gamer_app` en Workbench (sección 1).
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

La base de datos trae 3 usuarios de la aplicación: `admin` (rol ADMIN),
`jugador1` y `jugador2` (rol USER). Sus contraseñas de demostración se entregan
en el informe de la actividad, no en el repositorio.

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
5. Ingresa con `jugador1` (contraseña en el informe): vuelves directo al detalle del evento.
6. En el detalle, baja a **Comentarios y valoraciones**: escribe un comentario,
   elige las estrellas y, si quieres, agrega una foto o un link de YouTube.
7. Al publicar, el comentario aparece en la lista y el formulario se reemplaza
   por "Ya publicaste tu comentario en este evento" (uno por usuario y evento).
8. **Compartir**: los botones abren WhatsApp, X o Facebook con el enlace del evento.
9. **Cerrar sesión**: vuelves al login con el mensaje de sesión cerrada.

Las fotos quedan en `backend/uploads/fotos/` (fuera del repositorio, ver `.gitignore`),
con un nombre aleatorio generado por el backend. Solo se aceptan archivos que realmente
sean JPG o PNG (se revisa su contenido, no la extensión) de hasta 2 MB.

## Pruebas unitarias y cobertura

Cada capa tiene sus pruebas en `src/test/java` (JUnit 5, Mockito, MockMvc y
Spring Security Test). La cobertura se mide con **JaCoCo**.

Las pruebas **no necesitan MySQL, ni el backend levantado, ni credenciales**:

- El backend usa una base **H2 en memoria** con datos ficticios
  (`backend/src/test/resources/datos-prueba.sql`) y su propia configuración
  (`backend/src/test/resources/application.properties`). No lee `backend/config/`.
- El frontend reemplaza al backend con **mocks** (Mockito).

```powershell
cd <ruta>\gamer-eventos\backend     # o frontend
.\mvnw.cmd clean test       # ejecuta las pruebas y genera el reporte de cobertura
.\mvnw.cmd clean verify     # además exige al menos 90 % de cobertura (si no, el build falla)
```

El reporte queda en `target/site/jacoco/index.html` de cada capa (ábrelo con el
navegador). La columna **Cov.** de *Instructions* es el porcentaje de cobertura;
en el detalle de cada clase, las líneas verdes están probadas, las amarillas
parcialmente y las rojas no.

| Capa | Qué se prueba |
|------|---------------|
| Frontend | Rutas públicas y privadas, login contra el backend (correcto, incorrecto y backend caído), CSRF, cabeceras de seguridad, sesión expirada, llamadas a la API con token, comentarios y fotos |
| Backend | APIs públicas y privadas con JWT (válido, vencido, de otra clave), solo ADMIN en actuator, login con BCrypt sin revelar qué usuarios existen, validaciones de comentarios, fotos (tipo real, tamaño, path traversal), búsqueda con filtros e intentos de inyección SQL |

## Versiones

| Marca en git    | Descripción |
|-----------------|-------------|
| `v1-vulnerable` | Versión analizada en el primer escaneo de ZAP |
| `v2-segura`     | Versión con las correcciones de los hallazgos de ZAP y de la revisión del código |
| `v3-final`      | Entrega de la semana 3 |
| `v4-pre-analisis` | Comentarios, valoraciones, fotos y compartir. Versión analizada con SpotBugs + Find Security Bugs (contiene vulnerabilidades a corregir) |
| `v5-final`      | Correcciones del análisis con SpotBugs: inyección SQL, path traversal en las fotos y limpieza de datos en logs y redirecciones |
| `v6-cobertura-inicial` | Credenciales fuera de git. Línea base de cobertura: JaCoCo y solo la prueba por defecto de Spring Initializr (`contextLoads`) en cada capa |
| `v6-final`      | Pruebas unitarias de todas las clases, con al menos 90 % de cobertura por capa |

Para ver las diferencias entre dos versiones: `git diff v1-vulnerable v2-segura`

> **Para abrir una versión anterior, usa `git worktree`, no `git checkout`.**
> Las versiones `v1` a `v5` tienen `backend/config/application.properties` dentro
> de git. Un `git checkout` de esas versiones en la carpeta principal reemplazaría
> tu archivo local (con la contraseña nueva) por el antiguo, y al volver a `main`
> git lo borraría. Con `worktree` la versión antigua queda en otra carpeta:
>
> ```powershell
> git worktree add --detach ..\gamer-eventos-v5 v5-final
> ```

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
| `Access denied for user 'gamer_app'@'localhost'` | La contraseña de `backend/config/application.properties` no coincide con la de `gamer_app`, o el usuario sigue bloqueado. Repite el `ALTER USER` de la sección 1. |
| `Port 8080 was already in use` | Otro programa usa el puerto (por ejemplo ZAP). Ver `docs/ZAP.md`. |
| `Schema-validation: wrong column type` | Avísame el mensaje completo (diferencia entre la tabla y el código). |
| `JAVA_HOME not found` | Instala Java 17 y verifica `java -version`. |
| "El servicio no está disponible" al iniciar sesión | Revisa que el backend esté corriendo en la otra ventana. |
| "Tu sesión expiró" | Se reinició el backend o pasaron 60 minutos: vuelve a iniciar sesión. |
