# course-enrollment-api

API de una unidad académica ficticia: inscribe estudiantes y les asigna cursos.
Curso Software Avanzado, CUNOC-USAC.

## Ejecutar

Requisitos: JDK 25 y Docker. Maven lo descarga el wrapper.

Primero los secretos, que no se versionan: copiar `.env.example` como `.env` y completar sus valores. Sin ellos la API
no arranca.

| Variable | Para qué |
|---|---|
| `DB_USER`, `DB_PASSWORD` | Acceso a PostgreSQL |
| `JWT_SECRET` | Clave que firma los tokens, de al menos 32 bytes. Se genera con `openssl rand -hex 32` |
| `ADMIN_PASSWORD`, `ASSISTANT_PASSWORD` | Contraseñas de los usuarios `admin` y `asistente`, que se crean en el primer arranque |

Luego, un solo comando levanta PostgreSQL y la API:

```bash
docker compose up -d --wait && ./mvnw spring-boot:run      # Windows (cmd): mvnw.cmd spring-boot:run
```

Los datos quedan en el volumen `enrollment-data` y sobreviven a `docker compose down`; con `-v` se borran.

- API: http://localhost:8080 (otro puerto: `PORT=8081 ./mvnw spring-boot:run`)
- Swagger UI: http://localhost:8080/swagger-ui.html, que muestra [docs/openapi.yaml](docs/openapi.yaml)
- Peticiones de éxito y error: [colección de Postman](#probar-con-postman)
- Pruebas: `./mvnw verify` (las `*IT` levantan su propio PostgreSQL en Docker; `./mvnw test` corre solo las que no lo
  necesitan)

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

## Operaciones

Todas piden un token, salvo el inicio de sesión. Fuera de la API solo es pública la documentación.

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
| Crear los usuarios al arrancar | Insertarlos en una migración | Ninguna contraseña ni hash queda en Git | Cambiar la contraseña en `.env` no cambia la de un usuario ya creado |

### Datos y transacción

`Asignar curso` corre en una sola transacción: bloquea la fila del curso, descuenta un lugar y guarda la asignación con
su fecha. Si algo falla, no queda ningún cambio. `AssignCourseTransactionIT` lo comprueba con un fallo a mitad de la
operación y con diez peticiones simultáneas por tres lugares.

Las migraciones están en [src/main/resources/db/migration](src/main/resources/db/migration). La base repite las reglas
que dependen de los datos: carné y código únicos, curso no repetido por estudiante y lugares nunca negativos.

## Licencia

[MIT](LICENSE)
