# course-enrollment-api

API de una unidad académica ficticia: inscribe estudiantes y les asigna cursos.
Curso Software Avanzado, CUNOC-USAC.

## Ejecutar

Requisitos: JDK 25 y Docker. Maven lo descarga el wrapper.

Primero las credenciales de la base, que no se versionan: copiar `.env.example` como `.env` y cambiar la contraseña.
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
2. Elegir el entorno `course-enrollment-api (local)`.
3. Con la API levantada, ejecutar la colección completa con **Run**, o cada petición en orden.

Cada petición indica en su nombre el código esperado y lo comprueba. Los ids se guardan solos y la colección se puede
repetir sin borrar los datos.

| Carpeta | Respuestas |
|---|---|
| Estudiantes | 201, 400 y 409 |
| Cursos | 201 y 400 |
| Asignación de cursos | 200, 201, 404, 409 y 422 |
| Estudiantes por rango de fechas | 200, 400 y 404 |

Las mismas peticiones, sin Postman: [http/enrollment-api.http](http/enrollment-api.http).

## Operaciones

| Método y ruta | Reglas |
|---|---|
| `POST /api/students` | El carné es único |
| `POST /api/courses` | El código es único; el cupo es mayor que cero |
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
domain                  Student, Course y CourseAssignment, con sus reglas y errores: Java puro
infrastructure          adaptadores JPA y JDBC que implementan los puertos
shared/errors           traducción única de excepciones a Problem Details
```

`Asignar curso` paso a paso: `AssignCourseEndpoint` valida la forma y convierte el Request en
`AssignCourseCommand`; `AssignCourseUseCase` aplica las cuatro reglas sin conocer HTTP ni JPA, y lanza una
excepción de negocio si alguna falla; `GlobalExceptionHandler` la convierte en el código HTTP.
`ArchitectureTest` falla en `verify` si una capa interna depende de una externa.

### Errores

Todos usan Problem Details (RFC 9457), incluidos los del propio framework.

| HTTP | Cuándo |
|---|---|
| 400 | Forma inválida, con los campos en `errors`; o rango de fechas invertido |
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

### Datos y transacción

`Asignar curso` corre en una sola transacción: bloquea la fila del curso, descuenta un lugar y guarda la asignación con
su fecha. Si algo falla, no queda ningún cambio. `AssignCourseTransactionIT` lo comprueba con un fallo a mitad de la
operación y con diez peticiones simultáneas por tres lugares.

Las migraciones están en [src/main/resources/db/migration](src/main/resources/db/migration). La base repite las reglas
que dependen de los datos: carné y código únicos, curso no repetido por estudiante y lugares nunca negativos.

## Licencia

[MIT](LICENSE)
