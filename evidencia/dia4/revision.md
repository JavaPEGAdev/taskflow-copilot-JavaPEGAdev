# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `6e48cfec-eb9f-4885-a401-175790f01854`  
> - **Started:** 10/12/2026, 5:33:23 p.m.  
> - **Duration:** 27s  
> - **Exported:** 10/12/2026, 5:33:50 p.m.  

---

<sub>4s</sub>

### User

Revisa evidencia/dia4/summary.diff contra la especificación specs/summary.md.

---

<sub>8s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\evidencia\\dia4\\summary.diff.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\evidencia\dia4\summary.diff`

<details>
<summary>281 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ReportController.java b/src/main/java/com/taskflow/controller/ReportController.java
deleted file mode 100644
index 3038480..0000000
--- a/src/main/java/com/taskflow/controller/ReportController.java
+++ /dev/null
@@ -1,30 +0,0 @@
-package com.taskflow.controller;
-
-import com.taskflow.dto.ProjectProgressResponse;
-import com.taskflow.service.ProjectService;
-import io.swagger.v3.oas.annotations.Operation;
-import io.swagger.v3.oas.annotations.tags.Tag;
-import org.springframework.web.bind.annotation.GetMapping;
-import org.springframework.web.bind.annotation.RestController;
-
-import java.util.List;
-
-/** Rutas HTTP de reportes. */
-@RestController
-@Tag(name = "Reports", description = "Reportes de avance de los proyectos.")
-public class ReportController {
-
-    private final ProjectService projectService;
-
-    public ReportController(ProjectService projectService) {
-        this.projectService = projectService;
-    }
-
-    /** GET /reports/progress — avance de todos los proyectos. */
-    @Operation(summary = "Obtiene el avance de todos los proyectos",
-            description = "Devuelve el total y las tareas terminadas de cada proyecto, con su porcentaje de avance.")
-    @GetMapping("/reports/progress")
-    public List<ProjectProgressResponse> getProgress() {
-        return projectService.progresoPorProyecto();
-    }
-}
diff --git a/src/main/java/com/taskflow/dto/ProjectProgressResponse.java b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
deleted file mode 100644
index 64ee718..0000000
--- a/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
+++ /dev/null
@@ -1,13 +0,0 @@
-package com.taskflow.dto;
-
-/**
- * Avance de un proyecto: total de tareas, tareas terminadas y porcentaje completado.
- */
-public record ProjectProgressResponse(
-        Long projectId,
-        String projectName,
-        long totalTasks,
-        long doneTasks,
-        double percentDone
-) {
-}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index d8cc6c4..544fabc 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,7 +1,6 @@
 package com.taskflow.mapper;
 
 import com.taskflow.dto.ProjectResponse;
-import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.model.Project;
 import com.taskflow.model.TaskStatus;
@@ -33,11 +32,4 @@ public final class ProjectMapper {
         return new ProjectSummaryResponse(proyecto.getId(), proyecto.getName(),
                 totalTareas, porEstado, vencidas);
     }
-
-    /** Mapea los conteos calculados del proyecto a su DTO de avance. */
-    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks,
-                                                    long doneTasks, double percentDone) {
-        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),
-                totalTasks, doneTasks, percentDone);
-    }
 }
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index a2727ce..0376ab5 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,7 +1,6 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
-import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.mapper.ProjectMapper;
@@ -85,24 +84,6 @@ public class ProjectService {
         return ProjectMapper.aResumen(proyecto, tareas.size(), porEstado, vencidas);
     }
 
-    /** Devuelve el avance de todos los proyectos, ordenados por id ascendente. */
-    public List<ProjectProgressResponse> progresoPorProyecto() {
-        return projectRepository.findAll().stream()
-                .sorted((primero, segundo) -> primero.getId().compareTo(segundo.getId()))
-                .map(proyecto -> {
-                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
-                    long totalTasks = tareas.size();
-                    long doneTasks = tareas.stream()
-                            .filter(tarea -> tarea.getStatus() == TaskStatus.DONE)
-                            .count();
-                    double percentDone = totalTasks == 0
-                            ? 0.0
-                            : Math.round(doneTasks * 1000.0 / totalTasks) / 10.0;
-                    return ProjectMapper.aProgreso(proyecto, totalTasks, doneTasks, percentDone);
-                })
-                .toList();
-    }
-
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/test/java/com/taskflow/integration/ProjectSummarySecurityTest.java b/src/test/java/com/taskflow/integration/ProjectSummarySecurityTest.java
new file mode 100644
index 0000000..a8c00f1
--- /dev/null
+++ b/src/test/java/com/taskflow/integration/ProjectSummarySecurityTest.java
@@ -0,0 +1,26 @@
+package com.taskflow.integration;
+
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.context.SpringBootTest;
+import org.springframework.test.context.ActiveProfiles;
+import org.springframework.test.web.servlet.MockMvc;
+
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@SpringBootTest
+@AutoConfigureMockMvc
+@ActiveProfiles("test")
+class ProjectSummarySecurityTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @Test
+    void getResumen_sinToken_devuelve401() throws Exception {
+        mockMvc.perform(get("/projects/2/summary"))
+                .andExpect(status().isUnauthorized());
+    }
+}
diff --git a/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
deleted file mode 100644
index 6a32ceb..0000000
--- a/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
+++ /dev/null
@@ -1,54 +0,0 @@
-package com.taskflow.slice;
-
-import com.taskflow.controller.ReportController;
-import com.taskflow.dto.ProjectProgressResponse;
-import com.taskflow.security.JwtAuthenticationFilter;
-import com.taskflow.service.ProjectService;
-import org.junit.jupiter.api.Test;
-import org.springframework.beans.factory.annotation.Autowired;
-import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
-import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
-import org.springframework.test.context.bean.override.mockito.MockitoBean;
-import org.springframework.test.web.servlet.MockMvc;
-
-import java.util.List;
-
-import static org.mockito.Mockito.when;
-import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
-import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
-import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
-
-/** Slice web de GET /reports/progress. */
-@WebMvcTest(ReportController.class)
-@AutoConfigureMockMvc(addFilters = false)
-class ProgresoProyectosControllerTest {
-
-    @Autowired
-    private MockMvc mockMvc;
-
-    @MockitoBean
-    private ProjectService projectService;
-
-    @MockitoBean
-    private JwtAuthenticationFilter jwtAuthenticationFilter;
-
-    @Test
-    void getProgress_devuelve200ConCadaCampo() throws Exception {
-        when(projectService.progresoPorProyecto()).thenReturn(List.of(
-                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
-                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3)));
-
-        mockMvc.perform(get("/reports/progress"))
-                .andExpect(status().isOk())
-                .andExpect(jsonPath("$[0].projectId").value(1))
-                .andExpect(jsonPath("$[0].projectName").value("Plataforma TaskFlow"))
-                .andExpect(jsonPath("$[0].totalTasks").value(5))
-                .andExpect(jsonPath("$[0].doneTasks").value(1))
-                .andExpect(jsonPath("$[0].percentDone").value(20.0))
-                .andExpect(jsonPath("$[1].projectId").value(2))
-                .andExpect(jsonPath("$[1].projectName").value("App Móvil"))
-                .andExpect(jsonPath("$[1].totalTasks").value(3))
-                .andExpect(jsonPath("$[1].doneTasks").value(1))
-                .andExpect(jsonPath("$[1].percentDone").value(33.3));
-    }
-}
diff --git a/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
deleted file mode 100644
index 1c7ce20..0000000
--- a/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
+++ /dev/null
@@ -1,69 +0,0 @@
-package com.taskflow.unit;
-
-import com.taskflow.dto.ProjectProgressResponse;
-import com.taskflow.exception.TaskValidationException;
-import com.taskflow.model.Priority;
-import com.taskflow.model.Project;
-import com.taskflow.model.Task;
-import com.taskflow.model.TaskStatus;
-import com.taskflow.repository.ProjectRepository;
-import com.taskflow.repository.TaskRepository;
-import com.taskflow.repository.UserRepository;
-import com.taskflow.service.ProjectService;
-import org.junit.jupiter.api.Test;
-import org.junit.jupiter.api.extension.ExtendWith;
-import org.mockito.InjectMocks;
-import org.mockito.Mock;
-import org.mockito.junit.jupiter.MockitoExtension;
-
-import java.util.List;
-
-import static org.junit.jupiter.api.Assertions.assertEquals;
-import static org.mockito.Mockito.when;
-
-/** Unit del avance de proyectos: repositorios mockeados y tareas reales. */
-@ExtendWith(MockitoExtension.class)
-class ProgresoProyectosServiceTest {
-
-    @Mock
-    private ProjectRepository projectRepository;
-
-    @Mock
-    private TaskRepository taskRepository;
-
-    @Mock
-    private UserRepository userRepository;
-
-    @InjectMocks
-    private ProjectService service;
-
-    @Test
-    void progresoPorProyecto_cuentaRedondeaYOrdena() throws TaskValidationException {
-        Project proyecto1 = new Project(1L, "Plataforma TaskFlow", "d", 1L, null);
-        Project proyecto2 = new Project(2L, "App Móvil", "d", 1L, null);
-        Project proyecto3 = new Project(3L, "Migración Legacy", "d", 1L, null);
-        when(projectRepository.findAll()).thenReturn(List.of(proyecto3, proyecto1, proyecto2));
-        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
-                tarea(1L, 1L, TaskStatus.DONE),
-                tarea(2L, 1L, TaskStatus.TODO),
-                tarea(3L, 1L, TaskStatus.TODO),
-                tarea(4L, 1L, TaskStatus.IN_PROGRESS),
-                tarea(5L, 1L, TaskStatus.TODO)));
-        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
-                tarea(6L, 2L, TaskStatus.DONE),
-                tarea(7L, 2L, TaskStatus.TODO),
-                tarea(8L, 2L, TaskStatus.TODO)));
-        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());
-
-        assertEquals(List.of(
-                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
-                new ProjectProgressResponse(2L, "App Móvil", 3, 1, 33.3),
-                new ProjectProgressResponse(3L, "Migración Legacy", 0, 0, 0.0)
-        ), service.progresoPorProyecto());
-    }
-
-    private Task tarea(Long id, Long projectId, TaskStatus status) throws TaskValidationException {
-        return new Task(id, "Tarea " + id, "d", status, Priority.MED,
-                projectId, 1L, null);
-    }
-}


[cost: 0% used · $0.30 left]
```

</details>


---

<sub>8s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\specs\\summary.md.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\specs\summary.md`

<details>
<summary>53 lines</summary>

````
## Qué se pide

Un endpoint nuevo, `GET /projects/{id}/summary`, que resume un proyecto: **cuántas tareas tiene en
cada estado y cuántas están vencidas**. Sirve para pintar un tablero sin descargar todas las tareas del
proyecto. Pide el token de `POST /auth/login`, como todo lo que no es público.

## Respuesta 200

```json
{
  "projectId": 2,
  "projectName": "App Móvil",
  "totalTasks": 4,
  "byStatus": { "TODO": 1, "IN_PROGRESS": 2, "DONE": 1 },
  "overdue": 1
}
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto pedido |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `byStatus` | objeto | una clave por cada valor de `TaskStatus` (`TODO`, `IN_PROGRESS`, `DONE`), **siempre las tres**, aunque valgan 0 |
| `overdue` | número | cuántas tareas del proyecto cumplen `Task.estaVencida()` |

## Reglas

1. **Vencida** es exactamente lo que ya dice `Task.estaVencida()`: tiene fecha límite, la fecha ya pasó y
   el estado no es `DONE`. Se reutiliza ese método; no se reescribe la regla en el servicio.
2. Un proyecto **sin tareas** responde 200 con `totalTasks` 0, las tres claves de `byStatus` en 0 y `overdue` 0.
3. Un proyecto **que no existe** responde **404** con el `ErrorResponse` uniforme de siempre
   (`ProjectNotFoundException`, igual que `GET /projects/{id}`).
4. **Sin token** responde **401**, como todo lo que no es público.
5. Cualquier usuario autenticado puede pedir el resumen de cualquier proyecto (igual que `GET /projects/{id}/tasks`).

## Resultado esperado con la semilla del perfil `h2`

| Petición | `totalTasks` | `byStatus` | `overdue` |
|---|---|---|---|
| `GET /projects/1/summary` | 5 | `TODO` 3 · `IN_PROGRESS` 1 · `DONE` 1 | 0 (la tarea 2 tiene fecha pasada, pero está `DONE`) |
| `GET /projects/2/summary` | 4 | `TODO` 1 · `IN_PROGRESS` 2 · `DONE` 1 | 1 (la tarea 7) |
| `GET /projects/3/summary` | 0 | `TODO` 0 · `IN_PROGRESS` 0 · `DONE` 0 | 0 |
| `GET /projects/99/summary` | — | — | 404 |

Si antes de probar creaste tareas en un proyecto (por la UI o con el servidor MCP), `totalTasks` y
`TODO` de ese proyecto suben en la misma cantidad. Al reiniciar la app con el perfil `h2` vuelven a
ser los de la tabla.

## Cómo se construye (convenciones de TaskFlow)

- DTO de salida: un `record` en `com.taskflow.dto`, `ProjectSummaryResponse`.
- La lógica de conteo va en el servicio (`ProjectService`), no en el controller.
- El controller solo traduce HTTP: busca el proyecto (404 si no existe) y delega.
- Tests:
  - **unit** del servicio con Mockito: un proyecto con tareas en los tres estados y una vencida; un proyecto sin tareas.
  - **slice** `@WebMvcTest` del controller: 200 con el JSON de arriba y 404 con un proyecto inexistente.
- `mvn -q test` en verde al terminar, sin modificar tests existentes.

## Criterios de aceptación

- [ ] `GET /projects/2/summary` con el token de `ana` devuelve el JSON del ejemplo.
- [ ] `GET /projects/3/summary` devuelve ceros en los cinco números.
- [ ] `GET /projects/99/summary` devuelve 404.
- [ ] `mvn -q test` en verde: los tests de antes más los nuevos.


[cost: 0% used · $0.30 left]
````

</details>


---

<sub>12s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\mapper\\ProjectMapper.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\mapper\ProjectMapper.java`

<details>
<summary>30 lines</summary>

```
package com.taskflow.mapper;

import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;

import java.util.Map;

/**
 * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
 *
 * Mapeo trivial: la entidad guarda 'ownerId' directo (no un objeto User), así que aResponse no
 * deriva el id desde un objeto — lee p.getOwnerId() tal cual. Cuando el
 * dominio coincide con el contrato de salida (ProjectResponse con ownerId Long), el mapeo es una línea.
 */
public final class ProjectMapper {

    private ProjectMapper() {
        // no instanciable
    }

    /** Entidad -> DTO de salida. ownerId sale directo del campo (sin puente por objeto). */
    public static ProjectResponse aResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                p.getOwnerId(), p.getCreatedAt());
    }

    /** Mapea el resumen calculado del proyecto a su DTO de salida. */
    public static ProjectSummaryResponse aResumen(Project proyecto, long totalTareas,
                                                   Map<TaskStatus, Long> porEstado, long vencidas) {
        return new ProjectSummaryResponse(proyecto.getId(), proyecto.getName(),
                totalTareas, porEstado, vencidas);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>12s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\service\\ProjectService.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\service\ProjectService.java`

<details>
<summary>113 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.model.User;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * ProjectService — la capa de negocio del lado Project. Cero HTTP aquí (el "no existe" se traduce con
 * orElseThrow -> ProjectNotFoundException; el advice le pone el 404).
 *
 * Dos decisiones que se ven aquí:
 *   - Project guarda un ownerId (Long), no un objeto User, así que 'crear' y 'reemplazar' manejan
 *     ese Long. 'crear' construye con id null y la BD asigna el id (IDENTITY).
 *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
 *     con un stream: el filtro lo hace la BD.
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;   // para resolver el owner desde el username del JWT

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    /** Todos los proyectos. */
    public List<Project> listar() {
        return projectRepository.findAll();
    }

    /** Un proyecto por id (el Optional sube tal cual: el controller decide 404 vs 200). */
    public Optional<Project> buscarPorId(Long id) {
        return projectRepository.findById(id);
    }

    /**
     * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
     * el WHERE project_id = ? lo hace
     * la BD (viajan solo las filas del proyecto). "no existe el proyecto" (404) lo decide el
     * controller con buscarPorId; ESTE método, si el proyecto existe pero no tiene tareas, devuelve
     * [] (-> 200 con []). No son lo mismo.
     */
    public List<Task> tareasDe(Long projectId) {
        return taskRepository.findByProjectId(projectId);
    }

    /** Resume las tareas del proyecto por estado y cuenta las que están vencidas. */
    public ProjectSummaryResponse resumen(Project proyecto) {
        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
        for (TaskStatus estado : TaskStatus.values()) {
            porEstado.put(estado, 0L);
        }

        long vencidas = 0;
        for (Task tarea : tareas) {
            porEstado.merge(tarea.getStatus(), 1L, Long::sum);
            if (tarea.estaVencida()) {
                vencidas++;
            }
        }

        return ProjectMapper.aResumen(proyecto, tareas.size(), porEstado, vencidas);
    }

    /**
     * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
     * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
     * Authentication). El dueño no lo decide el cliente ni una semilla: es QUIEN llama. createdAt = hoy;
     * id == null -> la BD lo asigna (IDENTITY).
     */
    public Project crear(ProjectRequest request, String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername)
                .orElseThrow(() -> new UsernameNotFoundException(ownerUsername));
        Project nuevo = new Project(null, request.name(), request.description(),
                owner.getId(), LocalDate.now());
        return projectRepository.save(nuevo);
    }

    /**
     * Reemplazo COMPLETO (PUT): existe -> reconstruye con el MISMO id, conservando ownerId y createdAt
     * (el cliente no los toca); name y description vienen del request. save con id presente = update.
     * No existe -> 404.
     */
    public Project reemplazar(Long id, ProjectRequest request) {
        Project actual = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        Project reemplazo = new Project(actual.getId(), request.name(), request.description(),
                actual.getOwnerId(), actual.getCreatedAt());
        return projectRepository.save(reemplazo);
    }

    /**
     * Elimina un proyecto (DELETE) con CASCADA MANUAL: borra primero sus tareas (regla "no Task sin
     * Project" — y además la FK task.project_id lo EXIGE: borrar el proyecto con tareas colgando daría
     * una violación de integridad) y luego el proyecto. No existe -> 404. La regla owner/ADMIN no
     * vive aquí: la aplica el @PreAuthorize del controller antes de llegar a este método.
     */
    public void eliminar(Long id) {
        projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        tareasDe(id).forEach(t -> taskRepository.deleteById(t.getId()));   // cascada manual (la FK obliga el orden)
        projectRepository.deleteById(id);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>12s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\controller\\ProjectController.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java`

<details>
<summary>134 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.dto.TaskResponse;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.mapper.ProjectMapper;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * ProjectController — la puerta HTTP de los proyectos: CRUD completo, en DTOs
 * (ProjectRequest / ProjectResponse); las tareas de un proyecto salen como TaskResponse.
 *
 * Repetición deliberada del patrón de TaskController: mismos gestos (201 + Location, @Valid, 404 vía
 * orElseThrow -> advice). Con el lado Project queda completa la tabla de endpoints de la API (menos /auth/*).
 */
@RestController
@Tag(name = "Projects", description = "CRUD de proyectos y sus tareas. Borrar un proyecto arrastra sus tareas (cascada).")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /projects — todos los proyectos como ProjectResponse. */
    @Operation(summary = "Lista todos los proyectos",
            description = "Devuelve todos los proyectos como ProjectResponse (lista vacía si no hay ninguno).")
    @GetMapping("/projects")
    public List<ProjectResponse> getProjects() {
        return projectService.listar().stream()
                .map(ProjectMapper::aResponse)
                .toList();
    }

    /** GET /projects/{id} — 200 con ProjectResponse; 404 uniforme si no existe. */
    @Operation(summary = "Obtiene un proyecto por id",
            description = "200 con el ProjectResponse; 404 uniforme si el id no existe.")
    @GetMapping("/projects/{id}")
    public ProjectResponse getProject(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return ProjectMapper.aResponse(proyecto);
    }

    /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si no existe el proyecto. */
    @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
            description = "Devuelve el total, el conteo por estado y las tareas vencidas; 404 si el proyecto no existe.")
    @GetMapping("/projects/{id}/summary")
    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
        Project proyecto = projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        return projectService.resumen(proyecto);
    }

    /**
     * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
     * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
     * ?status= es opcional (mismo enum que /tasks). Delega en ProjectService.tareasDe.
     */
    @Operation(summary = "Lista las tareas de un proyecto",
            description = "Tareas del proyecto como TaskResponse; 404 si el proyecto no existe, 200 con [] si no tiene tareas. Filtro opcional ?status=.")
    @GetMapping("/projects/{id}/tasks")
    public List<TaskResponse> getTareasDeProyecto(
            @PathVariable("id") Long id,
            @RequestParam(name = "status", required = false) TaskStatus status) {   // status: opcional
        projectService.buscarPorId(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));
        List<Task> tareas = projectService.tareasDe(id);
        if (status != null) {                          // filtro opcional por estado
            tareas = tareas.stream().filter(t -> t.getStatus() == status).toList();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /**
     * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
     * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
     * del token; el service lo resuelve a ownerId. El dueño es QUIEN crea, no una constante.
     */
    @Operation(summary = "Crea un proyecto",
            description = "El owner se toma del usuario autenticado (el username del JWT).")
    @PostMapping("/projects")
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request,
                                                         Authentication authentication) {
        Project creado = projectService.crear(request, authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/projects/{id}")
                .buildAndExpand(creado.getId())
                .toUri();
        return ResponseEntity.created(location).body(ProjectMapper.aResponse(creado));
    }

    /** PUT /projects/{id} — reemplazo COMPLETO. 200 con ProjectResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza un proyecto",
            description = "Conserva id, owner y createdAt; name y description vienen del cuerpo.")
    @PutMapping("/projects/{id}")
    public ProjectResponse updateProject(@PathVariable("id") Long id,
                                         @Valid @RequestBody ProjectRequest request) {
        Project actualizado = projectService.reemplazar(id, request);
        return ProjectMapper.aResponse(actualizado);
    }

    /**
     * DELETE /projects/{id} — 204 No Content; 404 si no existe. Borra en cascada las tareas del
     * proyecto (regla "no Task sin Project").
     *
     * La regla de negocio, aplicada: @PreAuthorize se evalúa ANTES del método: pasa si el
     * usuario es ADMIN o es el owner del proyecto (bean @projectSecurity, data-driven). Un USER que no
     * es owner -> 403 (la API SÍ sabe quién es, por eso 403 y no 401). Proyecto inexistente ->
     * esOwner devuelve true a propósito para que hable el 404 del servicio.
     */
    @Operation(summary = "Borra un proyecto y sus tareas",
            description = "Solo ADMIN o el owner. Un USER no-owner recibe 403.")
    @PreAuthorize("hasRole('ADMIN') or @projectSecurity.esOwner(#id, authentication.name)")
    @DeleteMapping("/projects/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable("id") Long id) {
        projectService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>12s</sub>

### `rg`

**ProjectSummaryResponse|summary|aResumen|resumen**

`"ProjectSummaryResponse|summary|aResumen|resumen" (src)`

<details>
<summary>53 matches</summary>

```
[grep content: 44 matches across 10 file(s) under C:/Users/52555/taskflow-copilot-JavaPEGAdev/src; delimited groups]

test/java/com/taskflow/integration/ProjectSummarySecurityTest.java:23:         mockMvc.perform(get("/projects/2/summary"))

test/java/com/taskflow/slice/ProjectSummaryControllerTest.java (4 match(es)):
  4: import com.taskflow.dto.ProjectSummaryResponse;
  42:         when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
  46:         mockMvc.perform(get("/projects/2/summary"))
  61:         mockMvc.perform(get("/projects/99/summary"))

test/java/com/taskflow/unit/ProjectSummaryServiceTest.java (7 match(es)):
  3: import com.taskflow.dto.ProjectSummaryResponse;
  44:     void resumen_cuentaEstadosYVencidas() throws TaskValidationException {
  51:         assertEquals(new ProjectSummaryResponse(1L, "Plataforma", 4,
  53:                 service.resumen(proyecto));
  57:     void resumen_proyectoSinTareas_todosLosConteosEnCero() {
  60:         assertEquals(new ProjectSummaryResponse(1L, "Plataforma", 0,
  62:                 service.resumen(proyecto));

main/java/com/taskflow/mapper/ProjectMapper.java (4 match(es)):
  4: import com.taskflow.dto.ProjectSummaryResponse;
  29:     /** Mapea el resumen calculado del proyecto a su DTO de salida. */
  30:     public static ProjectSummaryResponse aResumen(Project proyecto, long totalTareas,
  32:         return new ProjectSummaryResponse(proyecto.getId(), proyecto.getName(),

main/java/com/taskflow/dto/ProjectSummaryResponse.java:7: public record ProjectSummaryResponse(

main/java/com/taskflow/service/ProjectService.java (3 match(es)):
  4: import com.taskflow.dto.ProjectSummaryResponse;
  69:     public ProjectSummaryResponse resumen(Project proyecto) {
  84:         return ProjectMapper.aResumen(proyecto, tareas.size(), porEstado, vencidas);

main/java/com/taskflow/controller/TaskController.java (8 match(es)):
  58:     @Operation(summary = "Lista tareas",
  76:     @Operation(summary = "Lista tareas vencidas",
  84:     @Operation(summary = "Lista tareas sin responsable",
  92:     @Operation(summary = "Obtiene una tarea por id",
  106:     @Operation(summary = "Crea una tarea dentro de un proyecto",
  123:     @Operation(summary = "Reemplaza una tarea por completo",
  134:     @Operation(summary = "Borra una tarea",
  146:     @Operation(summary = "Cambia el estado de una tarea",

main/java/com/taskflow/controller/ProjectController.java (12 match(es)):
  5: import com.taskflow.dto.ProjectSummaryResponse;
  51:     @Operation(summary = "Lista todos los proyectos",
  61:     @Operation(summary = "Obtiene un proyecto por id",
  70:     /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si no existe el proyecto. */
  71:     @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
  73:     @GetMapping("/projects/{id}/summary")
  74:     public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  77:         return projectService.resumen(proyecto);
  85:     @Operation(summary = "Lista las tareas de un proyecto",
  105:     @Operation(summary = "Crea un proyecto",
  119:     @Operation(summary = "Reemplaza un proyecto",
  137:     @Operation(summary = "Borra un proyecto y sus tareas",

main/java/com/taskflow/controller/InfoController.java:36:     @Operation(summary = "Nombre y versión del servicio",

main/java/com/taskflow/controller/AuthController.java (3 match(es)):
  45:     @Operation(summary = "Registra un usuario",
  55:     @Operation(summary = "Autentica y devuelve un JWT",
  66:     @Operation(summary = "Datos del usuario autenticado",

[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\dto\\ProjectSummaryResponse.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\dto\ProjectSummaryResponse.java`

<details>
<summary>12 lines</summary>

```
package com.taskflow.dto;

import com.taskflow.model.TaskStatus;

import java.util.Map;

public record ProjectSummaryResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        Map<TaskStatus, Long> byStatus,
        long overdue
) {
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\test\\java\\com\\taskflow\\unit\\ProjectSummaryServiceTest.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\unit\ProjectSummaryServiceTest.java`

<details>
<summary>55 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectSummaryServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    private final Project proyecto = new Project(1L, "Plataforma", "d", 1L, null);

    @Test
    void resumen_cuentaEstadosYVencidas() throws TaskValidationException {
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
                tarea(1L, TaskStatus.TODO, LocalDate.now().minusDays(1)),
                tarea(2L, TaskStatus.TODO, null),
                tarea(3L, TaskStatus.IN_PROGRESS, null),
                tarea(4L, TaskStatus.DONE, LocalDate.now().minusDays(1))));

        assertEquals(new ProjectSummaryResponse(1L, "Plataforma", 4,
                Map.of(TaskStatus.TODO, 2L, TaskStatus.IN_PROGRESS, 1L, TaskStatus.DONE, 1L), 1),
                service.resumen(proyecto));
    }

    @Test
    void resumen_proyectoSinTareas_todosLosConteosEnCero() {
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of());

        assertEquals(new ProjectSummaryResponse(1L, "Plataforma", 0,
                Map.of(TaskStatus.TODO, 0L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), 0),
                service.resumen(proyecto));
    }

    private Task tarea(Long id, TaskStatus status, LocalDate dueDate) throws TaskValidationException {
        return new Task(id, "Tarea " + id, "d", status, Priority.MED, 1L, 1L, dueDate);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\test\\java\\com\\taskflow\\slice\\ProjectSummaryControllerTest.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\ProjectSummaryControllerTest.java`

<details>
<summary>55 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.ProjectController;
import com.taskflow.dto.ProjectSummaryResponse;
import com.taskflow.model.Project;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectSummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
        when(projectService.buscarPorId(2L))
                .thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
                2L, "App Móvil", 4,
                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L), 1));

        mockMvc.perform(get("/projects/2/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(2))
                .andExpect(jsonPath("$.projectName").value("App Móvil"))
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.byStatus.TODO").value(1))
                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
                .andExpect(jsonPath("$.byStatus.DONE").value(1))
                .andExpect(jsonPath("$.overdue").value(1));
    }

    @Test
    void getResumen_proyectoInexistente_devuelve404() throws Exception {
        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/projects/99/summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\model\\Task.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\model\Task.java`

<details>
<summary>226 lines</summary>

```
package com.taskflow.model;

import com.taskflow.exception.TaskValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Task — entidad central del dominio TaskFlow (persistida con JPA).
 *
 * Es una clase de dominio normal (8 campos, validaciones, comportamiento): NO hay un "modelo de
 * BD" aparte. Lo que la hace entidad, todo por anotación:
 *   - @Entity + @Table(name = "tasks"): esta clase mapea a la tabla TASKS.
 *   - @Id + @GeneratedValue(IDENTITY): el id lo asigna la BD (columna autoincremental). Nada de
 *     secuencia manual en Java: el id lo pone la BD y nadie más.
 *   - @Enumerated(STRING) en status y priority: se guardan como TEXTO ('TODO'), NUNCA como ORDINAL
 *     (0,1,2): reordenar o insertar un enum corrompería datos históricos. El orden LOW,MED,HIGH
 *     es contrato del SORT (compareTo), no del almacenamiento.
 *   - relación @ManyToOne Task->Project (patrón "asociación de solo lectura"): la COLUMNA la
 *     manda el escalar 'projectId' (por eso Task.crear, TaskService, mappers y DTOs hablan de projectId);
 *     el objeto 'project' solo NAVEGA. Frase ancla: "la columna manda; el objeto navega".
 *
 * Tensión JPA vs validaciones: JPA rehidrata
 * por reflexión con un constructor sin args protegido, SIN pasar por las validaciones. Está bien:
 * Task.crear(...) sigue siendo el ÚNICO camino de CREACIÓN de negocio; JPA solo REHIDRATA datos que
 * ya existían (la distinción crear/rehidratar).
 *
 * OJO: las columnas persistentes NO pueden ser 'final' (JPA las escribe por reflexión tras el no-arg);
 * por eso title/description/projectId/dueDate no son 'final'. La inmutabilidad
 * de negocio la sigue garantizando la ausencia de setters públicos para esos campos.
 */
@Entity
@Table(name = "tasks")
public class Task implements Comparable<Task> {

    // Reglas de longitud del título (regla de negocio).
    private static final int TITULO_MIN = 3;
    private static final int TITULO_MAX = 120;

    // id nace null; lo asigna la BD (IDENTITY). Ver setId (uso interno de JPA/repo).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    private String description;                 // por convención -> columna DESCRIPTION

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;                  // texto 'TODO'/'IN_PROGRESS'/'DONE' (nunca 0/1/2)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;                  // texto 'LOW'/'MED'/'HIGH'

    // La COLUMNA project_id la posee este escalar (insertable/updatable por default). Sigue siendo
    // el dueño: Task.crear, el mapper y el servicio hablan con projectId, no con el objeto.
    @Column(name = "project_id", nullable = false)
    private Long projectId;

    // assigneeId se queda Long a secas (juicio explícito): es nullable, NUNCA navegamos al User
    // completo al leer tareas, y las derived queries operan igual. No toda FK necesita ser objeto:
    // mapea objeto cuando NAVEGAS, deja el id cuando solo REFERENCIAS.
    @Column(name = "assignee_id")
    private Long assigneeId;

    private LocalDate dueDate;                  // por convención -> columna DUE_DATE (camelCase->snake_case)

    /**
     * Asociación de SOLO LECTURA hacia el proyecto. Comparte la MISMA columna project_id con
     * el escalar de arriba, pero marcada insertable=false/updatable=false: no escribe la columna (el
     * escalar lo hace), solo permite NAVEGAR (task.getProject().getName()). LAZY: no se carga hasta
     * que se toca — y fuera de una sesión abierta, tocarla lanza LazyInitializationException (por eso
     * la API responde con DTOs, nunca con la entidad).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", insertable = false, updatable = false)
    private Project project;

    /**
     * Constructor NO-ARG protegido: EXCLUSIVO de JPA (rehidratación por reflexión). Nunca es un camino
     * de creación de negocio. Su existencia es obligatoria para cualquier @Entity: sin él, al arrancar
     * Hibernate lanza "No default constructor for entity: com.taskflow.model.Task".
     */
    protected Task() {
        // solo para JPA: rehidratación, nunca creación de negocio
    }

    /**
     * Constructor de REHIDRATACIÓN: reconstruye una tarea que YA existía (semilla del DataSeeder,
     * datos releídos). Valida las INVARIANTES que siempre deben cumplirse (título y proyecto), pero
     * NO la regla temporal de dueDate: una tarea vencida es un dato válido que hay que poder releer.
     */
    public Task(Long id, String title, String description, TaskStatus status,
                Priority priority, Long projectId, Long assigneeId, LocalDate dueDate)
            throws TaskValidationException {
        // Invariante 1: título obligatorio, 3-120 chars.
        if (title == null || title.isBlank()) {
            throw new TaskValidationException("El título es obligatorio (no puede ir vacío).");
        }
        if (title.length() < TITULO_MIN || title.length() > TITULO_MAX) {
            throw new TaskValidationException(
                    "El título debe tener entre " + TITULO_MIN + " y " + TITULO_MAX
                            + " caracteres; recibí " + title.length() + ": \"" + title + "\".");
        }
        // Invariante 2: una tarea no puede existir sin proyecto (regla de negocio).
        if (projectId == null) {
            throw new TaskValidationException(
                    "Una tarea no puede existir sin proyecto (projectId == null).");
        }
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.projectId = projectId;
        this.assigneeId = assigneeId;
        this.dueDate = dueDate;
    }

    /**
     * Factory de CREACIÓN de negocio: añade la regla temporal (dueDate no en el pasado) y delega en
     * el constructor. id nace null, status nace TODO. La usan el mapper y el servicio tal cual: que
     * Task sea @Entity no cambia esta firma.
     */
    public static Task crear(String title, String description, Priority priority,
                             LocalDate dueDate, Long projectId, Long assigneeId)
            throws TaskValidationException {
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            throw new TaskValidationException(
                    "La fecha límite no puede estar en el pasado: " + dueDate + ".");
        }
        return new Task(null, title, description, TaskStatus.TODO, priority, projectId, assigneeId, dueDate);
    }

    // ---- Comportamiento: vive CON los datos ----

    /** true si tiene fecha, ya pasó, y la tarea aún no está terminada. */
    public boolean estaVencida() {
        return dueDate != null && dueDate.isBefore(LocalDate.now()) && status != TaskStatus.DONE;
    }

    // ---- Getters ----

    public Long getId() {
        return id;
    }

    /** Uso interno (JPA/repo) para el id autoincremental. Nadie más lo llama a mano. */
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * Navega al proyecto asociado (asociación de solo lectura). Fuera de una sesión JPA abierta puede
     * lanzar LazyInitializationException (por eso la API expone DTOs, no la entidad). En el runtime
     * nadie del camino principal lo usa; existe para NAVEGAR cuando haga falta.
     */
    public Project getProject() {
        return project;
    }

    // ---- Setters SOLO donde el dominio muta ----

    /**
     * Cambia el estado aplicando la regla de negocio: no se puede pasar a DONE una tarea sin
     * responsable (assigneeId). La regla vive AQUÍ, no en el servicio ni en el controller.
     */
    public void setStatus(TaskStatus status) throws TaskValidationException {
        if (status == TaskStatus.DONE && assigneeId == null) {
            throw new TaskValidationException(
                    "No se puede marcar como " + TaskStatus.DONE
                            + " una tarea sin responsable: \"" + title + "\".");
        }
        this.status = status;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    // ---- Identidad de ENTIDAD por id (literalmente lo que hace JPA) ----

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Task otra = (Task) o;
        return Objects.equals(id, otra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // ---- Orden natural por prioridad (Comparable) ----

    @Override
    public int compareTo(Task otra) {
        return this.priority.compareTo(otra.priority);
    }

    @Override
    public String toString() {
        return "Task{id=" + id
                + ", title='" + title + '\''
                + ", status=" + status
                + ", priority=" + priority
                + ", assigneeId=" + (assigneeId == null ? "sin asignar" : assigneeId)
                + ", dueDate=" + (dueDate == null ? "sin fecha" : dueDate)
                + (estaVencida() ? " *VENCIDA*" : "")
                + '}';
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>15s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\model\\TaskStatus.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\model\TaskStatus.java`

<details>
<summary>20 lines</summary>

```
package com.taskflow.model;

/**
 * TaskStatus — los 3 estados posibles de una tarea. Conjunto CERRADO que vigila el
 * compilador: nadie puede meter un "DONEE", como pasaría con String mágicos.
 *
 * Cada constante lleva su 'etiqueta' legible: un enum PUEDE tener campos y constructor.
 */
public enum TaskStatus {
    TODO("Por hacer"),
    IN_PROGRESS("En curso"),
    DONE("Hecha");

    private final String etiqueta;

    TaskStatus(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>27s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Bloquea | `src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java:1-54`; `src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java:1-69` | Tests existentes | El diff elimina ambos tests preexistentes. | Restaurarlos; la especificación pide no modificar tests existentes. |
| 2 | Corregir | `ReportController.java:1-30`; `ProjectProgressResponse.java:1-13`; `ProjectMapper.java` y `ProjectService.java` (método eliminado en el diff) | Alcance | Se elimina `/reports/progress` y su implementación, algo ajeno al resumen de proyectos. Esto retira funcionalidad fuera del alcance solicitado. | Mantener esa funcionalidad y limitar el cambio a la especificación. |

En el árbol actual, el resumen usa `Task.estaVencida()`, inicializa los tres estados y el controller delega tras comprobar que el proyecto existe. Los tests de servicio y del slice cubren tareas con los tres estados, proyecto vacío, respuesta 200 y proyecto inexistente; el test añadido cubre 401 sin token.

**Casos sin test:** ninguno de los casos requeridos por la especificación.

Veredicto: CAMBIOS PEDIDOS

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
