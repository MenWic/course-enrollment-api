# course-enrollment-api

API de una unidad académica ficticia: inscribe estudiantes y les asigna cursos.
Curso Software Avanzado, CUNOC-USAC.

## Ejecutar

Requisito: JDK 25. Maven lo descarga el wrapper y la base de datos es H2 en memoria.

```bash
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

- API: http://localhost:8080 (otro puerto: `PORT=8081 ./mvnw spring-boot:run`)
- Swagger UI: http://localhost:8080/swagger-ui.html, que muestra [docs/openapi.yaml](docs/openapi.yaml)
- Peticiones de ejemplo, con éxito y error: [http/enrollment-api.http](http/enrollment-api.http)
- Pruebas: `./mvnw verify`

## Operaciones

| Método y ruta | Reglas |
|---|---|
| `POST /api/students` | El carné es único |
| `POST /api/courses` | El código es único; el cupo es mayor que cero |
| `POST /api/students/{id}/courses` | Estudiante y curso existen; el curso no se repite; hay cupo |
| `GET /api/students/{id}/courses` | El estudiante existe |

## Arquitectura

Un slice por operación (REPR) y las dependencias siempre hacia adentro:

```text
usecases/<caso>/http    Endpoint, Request y Response: solo traducen HTTP
usecases/<caso>/core    Command o Query, UseCase y Result: aplican las reglas
core/port/out           contratos que el núcleo necesita de la persistencia
core/exception          errores que detecta el caso de uso, sin códigos HTTP
domain                  Student, Course y CourseAssignment, con sus reglas y errores: Java puro
infrastructure          adaptadores JPA que implementan los puertos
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
| 400 | Forma inválida; `errors` lista los campos |
| 404 | Estudiante o curso inexistente |
| 409 | Duplicado: carné, código o curso ya asignado |
| 422 | Regla de negocio: sin cupo |

### Decisiones

| Decisión | Alternativa descartada | Se gana | Se paga |
|---|---|---|---|
| H2 en memoria con JPA | Mapas en memoria | Arranca sin instalar nada y usa las mismas consultas y restricciones que una base real | Los datos se pierden al reiniciar |
| Un solo módulo con slices | Módulos `students` y `courses` separados | Menos piezas; asignar toca ambos en una transacción | Los límites entre estudiantes y cursos son por convención |
| Asignación propia que referencia por id | Lista de cursos dentro de `Student` | No se carga una colección para agregar un elemento | El cupo se valida contando asignaciones |
| Contrato OpenAPI escrito a mano | Generarlo con anotaciones | El contrato manda y los Endpoints quedan limpios | Se actualiza junto con el código |

**Límite conocido:** el cupo se compara contra el número de asignaciones, así que dos peticiones simultáneas por el
último lugar podrían entrar ambas. Los duplicados sí están protegidos por restricciones únicas.

## Licencia

[MIT](LICENSE)
