# Reglas de desarrollo

API de inscripción de cursos: Java 25, Spring Boot 4.2, Spring Security, PostgreSQL, Flyway, Docker. Paquete raíz
`gt.edu.cunoc.enrollment`.
Mandan los requisitos; estas reglas sirven para cumplirlos con código limpio, sin agregar lo que no piden.

## Estructura
1. Un slice por caso de uso: `usecases/<caso>/http` (`<Caso>Endpoint` con Request, Response y WebMapper privados)
   y `usecases/<caso>/core` (Command o Query, UseCase, Result). `<caso>` es el nombre de sus clases en minúsculas.
   Una consulta simple puede
   mapear desde su Response, sin WebMapper. Un slice no usa otro slice.
2. Dependencias hacia adentro: `http` → `core` → `domain`; `infrastructure` → `core` y `domain`. El dominio es Java
   puro. El núcleo no conoce HTTP, JPA ni proveedores. Lo comprueba `ArchitectureTest`.
3. Interfaces con prefijo `I`, solo para puertos de salida: en `core/port/out`, o en el `core` del slice si solo él lo
   usa. El Endpoint usa la clase del UseCase.
4. El UseCase es `@Service`, con un único método público `execute`, `@Transactional` si escribe. Quien descuenta cupo
   lee el curso con bloqueo.
5. La entidad JPA no sale de `infrastructure/persistence`. Entre entidades se referencia por id. El esquema solo cambia
   con una migración nueva en `db/migration`; una ya aplicada no se edita. SQL siempre con parámetros.

## Reglas y errores
6. Forma en el Request con Bean Validation; reglas en el UseCase o el dominio; unicidad también en la base, con una
   restricción con nombre que el adaptador traduce.
7. Las excepciones heredan de `shared/errors` y no conocen HTTP: `InvalidInput` 400, `Unauthenticated` 401,
   `NotFound` 404, `Conflict` 409 (duplicados), `BusinessRule` 422 (sin cupo). Solo `GlobalExceptionHandler` elige el
   código.
8. `docs/openapi.yaml` es la fuente de verdad y cambia en el mismo PR que el código.
9. Credenciales solo en variables de entorno o `.env`.
   Toda ruta nueva exige token. Si exige un permiso, se declara en `SecurityConfig` con `hasAuthority`, nunca por rol
   ni dentro del UseCase.
   El log nunca lleva cuerpos, parámetros, tokens ni datos personales. De Actuator solo se expone la salud.

## Estilo
10. Código en inglés (`carnet` se conserva por ser el término del negocio); mensajes y comentarios en español.
11. Guard clauses, métodos cortos, constructores explícitos, records para datos y visibilidad mínima.
12. Comentarios cortos sin punto final: el papel de la clase o el porqué, nunca lo que el código ya dice.
13. Prohibido `Impl`, `Manager`, `Helper`, `Utils`, `Service` y `Dto` en nombres. Nada "por si acaso".

## Pruebas
14. Reglas del UseCase y del dominio sin Spring y con fakes; contrato HTTP con MockMvc. Lo que toca la
    base es `*IT` y usa PostgreSQL con Testcontainers. Cada prueba verifica un resultado, con
    un nombre en inglés que describe el comportamiento.

## Revisión por roles
Se recorre al terminar cada caso de uso y de nuevo en el PR. Un hallazgo que rompe un requisito o una regla de
estructura bloquea el merge.

| Rol | Pregunta | Señales de alarma |
|---|---|---|
| Requisitos | ¿Cumple cada requisito, ni más ni menos? | Regla sin prueba, funcionalidad que nadie pidió |
| Arquitectura | ¿Las dependencias van hacia adentro y cada pieza se justifica? | Regla en el Endpoint, puerto sin uso, slice que llama a otro |
| Calidad | ¿Se lee de arriba abajo sin explicación? | Duplicación, nombre ambiguo, abstracción sin segundo uso |
| Contrato y errores | ¿El OpenAPI dice lo que la API responde? | Código sin documentar, error con otro formato, detalle interno expuesto |
| Seguridad | ¿Quién puede llamar y qué se expone? | Ruta pública sin motivo, secreto en Git, error que revela datos |
| Pruebas | ¿Fallarían si la regla se rompe? | Prueba que solo ejecuta código, dependencia del orden |

## Git
Los cambios entran a `main` por PR, con commits de un solo propósito y mensajes convencionales (`feat: ...`,
`docs: ...`).
