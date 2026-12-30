# course-enrollment-api

API de una unidad académica ficticia: inscribe estudiantes y les asigna cursos.
Curso Software Avanzado, CUNOC-USAC.

## Ejecutar

Requisito: Docker. La API arranca desde su imagen publicada, sin compilar ni instalar Java.

| | |
|---|---|
| Imagen | [`menwic/course-enrollment-api`](https://hub.docker.com/r/menwic/course-enrollment-api) |
| Etiqueta | `3.1.0`, para `linux/amd64` y `linux/arm64` |

1. Copiar `.env.example` como `.env` y completar sus valores. No se versiona, y sin ellos la API no arranca.

   | Variable | Para qué |
   |---|---|
   | `DB_USER`, `DB_PASSWORD` | Acceso a PostgreSQL |
   | `JWT_SECRET` | Clave que firma los tokens, de al menos 32 bytes. Se genera con `openssl rand -hex 32` |
   | `ADMIN_PASSWORD`, `ASSISTANT_PASSWORD` | Contraseñas de los usuarios `admin` y `asistente`, que se crean en el primer arranque |

2. Levantar PostgreSQL y la API. El comando termina cuando ambos están sanos:

   ```bash
   docker compose up -d --wait
   curl http://localhost:8080/actuator/health      # {"status":"UP"}
   ```

- API: http://localhost:8080 (otro puerto: `PORT=8081 docker compose up -d --wait`)
- Swagger UI: http://localhost:8080/swagger-ui.html, que muestra [docs/openapi.yaml](docs/openapi.yaml)
- Peticiones de éxito y error: [colección de Postman](#probar-con-postman)

Los datos quedan en el volumen `enrollment-data` y sobreviven a `docker compose down`; con `-v` se borran.

### Desde el código

Requiere JDK 25; Maven lo descarga el wrapper. En Docker queda solo PostgreSQL. Si la API ya corre ahí, detenerla antes
con `docker compose stop api`, porque usa el mismo puerto.

```bash
docker compose up -d --wait postgres && ./mvnw spring-boot:run      # Windows (cmd): mvnw.cmd spring-boot:run
```

Pruebas: `./mvnw verify` (las `*IT` levantan su propio PostgreSQL en Docker; `./mvnw test` corre solo las que no lo
necesitan).

### Publicar una versión

Con la misma versión en `pom.xml`, `docs/openapi.yaml`, `compose.yaml` y este README, y la sesión iniciada con `docker login`:

```bash
docker buildx build --platform linux/amd64,linux/arm64 -t menwic/course-enrollment-api:3.1.0 --push .
```

## Probar con Postman

1. Importar en Postman los dos archivos de [postman/](postman): la colección y su entorno.
2. Elegir el entorno `course-enrollment-api (local)` y escribir en `adminPassword` y `assistantPassword` las
   contraseñas de `.env`.
3. Con la API levantada, ejecutar la colección completa con **Run**, o cada petición en orden.

Cada petición indica en su nombre el código esperado y lo comprueba. Los tokens y los ids se guardan solos y la
colección se puede repetir sin borrar los datos.

| Carpeta | Respuestas |
|---|---|
| Autenticación y permisos | 200, 201, 401 y 403 |
| Estudiantes | 201, 400 y 409 |
| Cursos | 201 y 400 |
| Asignación de cursos | 200, 201, 404, 409 y 422 |
| Estudiantes por rango de fechas | 200, 400 y 404 |
| Diagnóstico | 200 |

Las mismas peticiones, sin Postman: [http/enrollment-api.http](http/enrollment-api.http).

## Autenticación y permisos

| Usuario | Puede |
|---|---|
| `admin` | Todo; su token trae el permiso `courses:write` |
| `asistente` | Todo, menos registrar cursos |

El token vence a los 30 minutos. En Postman lo obtienen y guardan las dos primeras peticiones; con `curl`:

```bash
curl -s http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username": "admin", "password": "<ADMIN_PASSWORD>"}'
# {"accessToken":"eyJhbGciOi...","tokenType":"Bearer","expiresIn":1800}
```

El token se envía en cada petición como `Authorization: Bearer <accessToken>`. En Swagger UI se pega en **Authorize**.

### Respuestas observadas

La misma petición con tres credenciales distintas:

```bash
TOKEN=<accessToken>
curl -i http://localhost:8080/api/courses -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"code": "SEG-1", "name": "Seguridad", "capacity": 30}'
```

Con el token de `admin`:

```text
HTTP/1.1 201
Content-Type: application/json

{"id":1,"code":"SEG-1","name":"Seguridad","capacity":30}
```

Sin la cabecera `Authorization`, o con un token vencido, alterado o de otro emisor:

```text
HTTP/1.1 401
WWW-Authenticate: Bearer
Content-Type: application/problem+json

{"detail":"Se requiere un token válido","instance":"/api/courses","status":401,"title":"No autenticado","type":"https://course-enrollment.example/problems/unauthorized"}
```

Con el token de `asistente`:

```text
HTTP/1.1 403
Content-Type: application/problem+json

{"detail":"No tiene permiso para realizar esta operación","instance":"/api/courses","status":403,"title":"Acceso denegado","type":"https://course-enrollment.example/problems/forbidden"}
```

Están en la carpeta «Autenticación y permisos» de la colección, y `SecurityIT` las comprueba.

## Diagnóstico

### Salud

`GET /actuator/health` es público y solo indica el estado, que incluye la conexión a la base. Docker lo consulta para
saber si el contenedor está sano. Ningún otro endpoint de Actuator está expuesto; lo comprueba `SecurityIT`.

```bash
curl -i http://localhost:8080/actuator/health
```

```text
HTTP/1.1 200
X-Trace-Id: aa19a34d-f7a1-4c93-a2ba-49f5d1ad160b
Content-Type: application/vnd.spring-boot.actuator.v3+json

{"status":"UP"}
```

Con la base detenida responde 503 y `{"status":"DOWN"}`.

### Log JSON

El perfil `docker`, que la imagen activa, escribe un objeto JSON por línea en formato ECS. Sin ese perfil el log es
texto, más cómodo al desarrollar. Para usarlo desde el código: `SPRING_PROFILES_ACTIVE=docker ./mvnw spring-boot:run`.

Cada petición tiene un `traceId` que aparece en todas sus líneas y vuelve en la cabecera `X-Trace-Id`. El cliente puede
enviar el suyo, de hasta 64 letras, números o guiones; si falta o no cumple, la API genera otro.

```bash
curl -H 'X-Trace-Id: demo-1' http://localhost:8080/api/students/1/courses
docker compose logs api --no-log-prefix | grep demo-1
```

```json
{"@timestamp":"2026-12-30T04:27:45.860069603Z","log":{"level":"INFO","logger":"gt.edu.cunoc.enrollment.shared.web.RequestTracingFilter"},"process":{"pid":1,"thread":{"name":"http-nio-8080-exec-2"}},"service":{"name":"course-enrollment-api","version":"3.1.0"},"message":"GET /api/students/1/courses -> 401 (25 ms)","traceId":"demo-1","ecs":{"version":"8.11"}}
```

Se registran método, ruta, código y duración. Nunca el cuerpo, los parámetros, el token ni las contraseñas; tampoco el
valor que choca con un duplicado en la base, ni el contenido de una petición mal formada. Lo comprueban
`RequestTracingIT`, `DatabaseConstraintsIT` y `RejectedRequestLogIT`.

## Operaciones

Todas piden un token, salvo el inicio de sesión. Fuera de la API solo son públicas la documentación y la salud.

| Método y ruta | Reglas |
|---|---|
| `POST /api/auth/login` | Usuario y contraseña correctos; entrega el token |
| `POST /api/students` | El carné es único |
| `POST /api/courses` | Exige el permiso `courses:write`; el código es único; el cupo es mayor que cero |
| `POST /api/students/{id}/courses` | Estudiante y curso existen; el curso no se repite; hay cupo. Descuenta un lugar y registra la fecha |
| `GET /api/students/{id}/courses` | El estudiante existe |
| `GET /api/courses/{code}/students?from=...&to=...` | El curso existe; `from` y `to` son días de Guatemala, ambos incluidos |

## Arquitectura

Un slice por operación (REPR) y las dependencias siempre hacia adentro:

```text
usecases/<caso>/http    Endpoint, Request y Response: solo traducen HTTP
usecases/<caso>/core    Command o Query, UseCase y Result: aplican las reglas
core/port/out           contratos que el núcleo necesita de la persistencia
core/exception          errores que detecta el caso de uso, sin códigos HTTP
domain                  Student, Course, CourseAssignment y User con su Role y permisos: Java puro
infrastructure          persistence (JPA y JDBC) y security (rutas, JWT y BCrypt): implementan los puertos
shared/errors           traducción única de excepciones a Problem Details
shared/web              identificador y registro de cada petición
```

`Asignar curso` paso a paso: `AssignCourseEndpoint` valida la forma y convierte el Request en
`AssignCourseCommand`; `AssignCourseUseCase` aplica las cuatro reglas sin conocer HTTP ni JPA, y lanza una
excepción de negocio si alguna falla; `GlobalExceptionHandler` la convierte en el código HTTP.
`ArchitectureTest` falla en `verify` si una capa interna depende de una externa.

### Errores

Todos usan Problem Details (RFC 9457), incluidos los del propio framework. La excepción es una URL mal formada (como
`/api//courses`), que se rechaza con 400 antes de llegar a la API.

| HTTP | Cuándo |
|---|---|
| 400 | Forma inválida, con los campos en `errors`; o rango de fechas invertido |
| 401 | Falta el token, no es válido o las credenciales son incorrectas |
| 403 | El token es válido, pero no trae el permiso |
| 404 | Estudiante o curso inexistente |
| 409 | Duplicado: carné, código o curso ya asignado |
| 422 | Regla de negocio: sin cupo |

### Decisiones

| Decisión | Alternativa descartada | Se gana | Se paga |
|---|---|---|---|
| Bloquear la fila del curso al asignar | `UPDATE` condicional sobre el cupo | La regla del cupo queda en `Course` y nadie toma el mismo lugar | Las asignaciones a un mismo curso se atienden una por una |
| Guardar los lugares disponibles | Contar asignaciones cada vez | La base puede impedir un cupo negativo con un `CHECK` | Dos tablas que deben cambiar en la misma transacción |
| Flyway crea el esquema y Hibernate lo valida | `ddl-auto` | El esquema es explícito, versionado y con sus restricciones | Cada cambio de entidad lleva su migración |
| Consulta por fechas con SQL y `JdbcClient` | Entidades JPA | Trae solo lo que responde, con parámetros con nombre | Un adaptador más |
| Pruebas con PostgreSQL en Docker | H2 en modo PostgreSQL | Se comprueban los bloqueos y restricciones reales | `verify` necesita Docker |
| Un solo módulo con slices | Módulos `students` y `courses` separados | Menos piezas; asignar toca ambos en una transacción | Los límites entre estudiantes y cursos son por convención |
| Asignación propia que referencia por id | Lista de cursos dentro de `Student` | No se carga una colección para agregar un elemento | Asignar modifica dos entidades en una transacción |
| Contrato OpenAPI escrito a mano | Generarlo con anotaciones | El contrato manda y los Endpoints quedan limpios | Se actualiza junto con el código |
| Autorizar por permiso y no por rol | `hasRole` | El endpoint dice qué exige; cambiar qué hace un rol no lo toca | Los permisos de cada rol viven en `Role`: cambiarlos pide desplegar |
| Autorizar en `SecurityConfig` | `@PreAuthorize` en los casos de uso | Las reglas de acceso se leen juntas y el núcleo no conoce Spring Security | La regla depende de la ruta, no del caso de uso |
| Permisos dentro del token | Consultarlos en cada petición | La API valida sola, sin sesión ni consulta a la base | Un cambio de permisos se aplica al vencer el token |
| Un solo `compose.yaml` con la imagen publicada | Otro archivo para desarrollo con `build:` | Un comando levanta todo y PostgreSQL se define una vez | Probar un cambio en contenedor pide construir la imagen con esa etiqueta |
| Log JSON de Spring Boot | Librería de logs o trazas distribuidas | Ninguna dependencia más | El `traceId` identifica la petición solo dentro de esta API |
| La salud incluye la base | Separar `liveness` y `readiness` | Una sola ruta pública que dice si la API puede atender | No distingue si falla la API o la base; eso lo dice el log |
| Crear los usuarios al arrancar | Insertarlos en una migración | Ninguna contraseña ni hash queda en Git | Cambiar la contraseña en `.env` no cambia la de un usuario ya creado |

### Datos y transacción

`Asignar curso` corre en una sola transacción: bloquea la fila del curso, descuenta un lugar y guarda la asignación con
su fecha. Si algo falla, no queda ningún cambio. `AssignCourseTransactionIT` lo comprueba con un fallo a mitad de la
operación y con diez peticiones simultáneas por tres lugares.

Las migraciones están en [src/main/resources/db/migration](src/main/resources/db/migration). La base repite las reglas
que dependen de los datos: carné y código únicos, curso no repetido por estudiante y lugares nunca negativos.

## Licencia

[MIT](LICENSE)
