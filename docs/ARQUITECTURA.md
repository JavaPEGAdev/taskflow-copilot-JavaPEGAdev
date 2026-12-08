# Arquitectura de TaskFlow

TaskFlow es una API REST construida con Spring Boot. El código de producción está bajo
`src/main/java/com/taskflow` y se organiza por responsabilidad; los controladores no acceden
directamente a la persistencia ni devuelven entidades JPA al cliente.

## Capas y paquetes

- `controller`: adapta HTTP al caso de uso. Recibe rutas y cuerpos, valida la entrada, delega en los
  servicios y devuelve códigos de estado y DTOs. Por ejemplo, `TaskController` está en
  `src/main/java/com/taskflow/controller/TaskController.java`.
- `service`: coordina los casos de uso y la persistencia. `TaskService` está en
  `src/main/java/com/taskflow/service/TaskService.java`; `ProjectService` resuelve operaciones de
  proyectos, incluida la consulta de tareas asociadas.
- `repository`: contratos de acceso a datos basados en Spring Data JPA. `TaskRepository` extiende
  `JpaRepository<Task, Long>`; Spring proporciona su implementación en tiempo de ejecución.
  Su archivo es `src/main/java/com/taskflow/repository/TaskRepository.java`.
- `model`: entidades y tipos del dominio. `Task` y sus reglas están en
  `src/main/java/com/taskflow/model/Task.java`; los estados y prioridades son tipos del dominio.
- `dto`: modelos de entrada y salida de la API, como `TaskRequest` y `TaskResponse`. La validación
  de los cuerpos HTTP se activa con Bean Validation y `@Valid`.
- `mapper`: conversión explícita entre DTOs y entidades. `TaskMapper` crea entidades nuevas o
  respuestas sin exponer la entidad al cliente.
- `security` y `config`: autenticación JWT y configuración transversal de Spring Security. Aquí
  están `JwtService`, `JwtAuthenticationFilter` y `SecurityConfig`.
- `exception`: excepciones de aplicación y tratamiento HTTP uniforme en `GlobalExceptionHandler`.

El recorrido habitual es `controller` → `service` → `repository` → base de datos. Las entidades del
dominio y los mappers enlazan ese recorrido con los DTOs de la API.

## Creación de una tarea en un proyecto

Para `POST /projects/{projectId}/tasks`, el cliente envía un `TaskRequest` y un `projectId` en la
ruta. El recorrido es:

1. Antes de llegar al controlador, la cadena de Spring Security procesa la solicitud. Como esta ruta
   no es pública, se requiere una autenticación válida; el filtro JWT establece el usuario autenticado
   si se presenta un token correcto.
2. `TaskController.createTask()` recibe la ruta y el cuerpo. `@Valid` aplica las restricciones del
   DTO; si no se cumplen, la solicitud falla con 400. El controlador consulta
   `ProjectService.buscarPorId(projectId)` y genera `ProjectNotFoundException` si el proyecto no
   existe.
3. El controlador delega la creación en `TaskService.crear(request, projectId)`. El servicio pasa el
   DTO al método `TaskMapper.aEntidadNueva()`, que construye la entidad con la fábrica `Task.crear()`.
   El identificador del proyecto proviene de la ruta.
4. `TaskService` llama a `TaskRepository.save(nueva)`. Spring Data JPA persiste la entidad `Task` en
   la base de datos y devuelve la entidad con su identificador generado.
5. El controlador convierte el resultado con `TaskMapper.aResponse()` y responde 201 Created, con
   `Location` apuntando a `/tasks/{id}` y el `TaskResponse` en el cuerpo.

Las clases centrales de este recorrido están en `src/main/java/com/taskflow/controller/TaskController.java`,
`src/main/java/com/taskflow/service/ProjectService.java`,
`src/main/java/com/taskflow/service/TaskService.java`,
`src/main/java/com/taskflow/mapper/TaskMapper.java` y
`src/main/java/com/taskflow/repository/TaskRepository.java`.

## Reglas de negocio

Las reglas propias de una tarea viven en `Task`, no en el controlador ni duplicadas en el servicio.
La fábrica `Task.crear()` inicializa una tarea en estado `TODO` y rechaza una fecha de vencimiento
pasada. `Task.estaVencida()` determina si una tarea con fecha ya vencida sigue sin completarse.
Cambiar el estado a `DONE` requiere que la tarea tenga responsable.

`TaskService` coordina esas reglas con el acceso a datos. Al cambiar el estado, traduce la excepción
de validación del dominio a `TaskStateException`; `GlobalExceptionHandler` la presenta como 422.
Los errores de validación de la solicitud se responden como 400 y los recursos inexistentes como
404. Así, la capa HTTP adapta los errores, mientras que las invariantes del dominio permanecen en
el modelo.

## Seguridad con JWT

`SecurityConfig` declara qué rutas son públicas y protege el resto. Entre las rutas públicas están
`/auth/**`, `/info`, Swagger, la consola H2 y los archivos de la interfaz web. Las operaciones
protegidas necesitan una solicitud con `Authorization: Bearer <token>`. Las restricciones de
autorización específicas también pueden aplicarse mediante `@PreAuthorize`; por ejemplo, borrar un
proyecto está limitado a su dueño o a un usuario `ADMIN`.

El login pasa por `AuthController` y `AuthService`; al autenticar correctamente, `JwtService` emite
un token firmado con el usuario como sujeto y una fecha de expiración. La firma permite comprobar
integridad, pero el contenido del JWT no está cifrado: no se deben incluir datos sensibles.

`JwtAuthenticationFilter` se ejecuta una vez por solicitud antes del controlador. Si encuentra un
Bearer token, `JwtService` verifica la firma y la expiración; después el filtro carga los datos
actuales del usuario mediante `JpaUserDetailsService` y construye la autenticación con sus
autoridades. Spring Security usa ese contexto para las reglas de acceso. Sin token, la solicitud
continúa como anónima y la configuración decide si la ruta lo permite; ante un token inválido o
expirado, el filtro responde 401.

La configuración y los componentes están en `src/main/java/com/taskflow/config/SecurityConfig.java`,
`src/main/java/com/taskflow/security/JwtAuthenticationFilter.java`,
`src/main/java/com/taskflow/security/JwtService.java`,
`src/main/java/com/taskflow/service/AuthService.java` y
`src/main/java/com/taskflow/service/JpaUserDetailsService.java`.

## Organización de los tests

Los tests están en `src/test/java/com/taskflow` y se agrupan por alcance:

- `unit`: pruebas de clases aisladas, normalmente con JUnit 5 y Mockito, sin iniciar Spring.
- `slice`: pruebas enfocadas en una capa con el contexto reducido, por ejemplo `@WebMvcTest` para
  controladores o `@DataJpaTest` para repositorios. `TaskControllerTest` y `TaskRepositoryTest`
  ilustran estos casos.
- `integration`: pruebas del flujo con `@SpringBootTest` y el perfil `test`, incluyendo
  autenticación y recorridos completos como `FlujoCompletoE2ETest`.

Las pruebas de integración que terminan en `*IT.java` usan Testcontainers y no se ejecutan con
`mvn test` salvo que se habilite `-Ddocker.tests=true`.
