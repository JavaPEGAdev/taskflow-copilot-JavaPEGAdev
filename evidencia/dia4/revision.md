# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `9394faf6-b1d8-4850-8e6b-6efe79e161fa`  
> - **Started:** 9/12/2026, 12:14:11 p.m.  
> - **Duration:** 39s  
> - **Exported:** 9/12/2026, 12:14:50 p.m.  

---

<sub>4s</sub>

### User

Revisa evidencia/dia4/summary.diff contra la especificación specs/summary.md.

---

<sub>5s</sub>

### `skill`

**crear-endpoint-taskflow**

<details>
<summary>Arguments</summary>

```json
{
  "skill": "crear-endpoint-taskflow"
}
```

</details>

```
Skill "crear-endpoint-taskflow" loaded successfully. Follow the instructions in the skill context.

[cost: 0% used · $0.30 left]
```


---

<sub>7s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\evidencia\\dia4\\summary.diff.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\evidencia\dia4\summary.diff`

<details>
<summary>395 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ProjectController.java b/src/main/java/com/taskflow/controller/ProjectController.java
index bef609e..7520688 100644
--- a/src/main/java/com/taskflow/controller/ProjectController.java
+++ b/src/main/java/com/taskflow/controller/ProjectController.java
@@ -2,6 +2,7 @@ package com.taskflow.controller;
 
 import com.taskflow.dto.ProjectRequest;
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.dto.TaskResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.mapper.ProjectMapper;
@@ -66,6 +67,16 @@ public class ProjectController {
         return ProjectMapper.aResponse(proyecto);
     }
 
+    /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si no existe el proyecto. */
+    @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
+            description = "Devuelve el total, el conteo por estado y las tareas vencidas; 404 si el proyecto no existe.")
+    @GetMapping("/projects/{id}/summary")
+    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
+        Project proyecto = projectService.buscarPorId(id)
+                .orElseThrow(() -> new ProjectNotFoundException(id));
+        return projectService.resumen(proyecto);
+    }
+
     /**
      * GET /projects/{id}/tasks — las tareas de un proyecto como TaskResponse. Distinción clave:
      * proyecto inexistente -> 404 (orElseThrow); proyecto sin tareas -> 200 con []. El filtro
diff --git a/src/main/java/com/taskflow/controller/TaskController.java b/src/main/java/com/taskflow/controller/TaskController.java
index 4cbc2b4..ecc8800 100644
--- a/src/main/java/com/taskflow/controller/TaskController.java
+++ b/src/main/java/com/taskflow/controller/TaskController.java
@@ -80,6 +80,14 @@ public class TaskController {
         return taskService.vencidas().stream().map(TaskMapper::aResponse).toList();
     }
 
+    /** GET /tasks/unassigned — tareas sin responsable ordenadas por fecha límite. */
+    @Operation(summary = "Lista tareas sin responsable",
+            description = "Devuelve las tareas sin responsable ordenadas por fecha límite ascendente.")
+    @GetMapping("/tasks/unassigned")
+    public List<TaskResponse> getUnassignedTasks() {
+        return taskService.sinResponsable().stream().map(TaskMapper::aResponse).toList();
+    }
+
     /** GET /tasks/{id} — 200 con TaskResponse, o 404 uniforme (orElseThrow -> advice). */
     @Operation(summary = "Obtiene una tarea por id",
             description = "200 con el TaskResponse; 404 uniforme si el id no existe.")
diff --git a/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
new file mode 100644
index 0000000..6ee77a0
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
@@ -0,0 +1,14 @@
+package com.taskflow.dto;
+
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
+
+public record ProjectSummaryResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        Map<TaskStatus, Long> byStatus,
+        long overdue
+) {
+}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index 38f44a0..544fabc 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,7 +1,11 @@
 package com.taskflow.mapper;
 
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
 
 /**
  * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
@@ -21,4 +25,11 @@ public final class ProjectMapper {
         return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
                 p.getOwnerId(), p.getCreatedAt());
     }
+
+    /** Mapea el resumen calculado del proyecto a su DTO de salida. */
+    public static ProjectSummaryResponse aResumen(Project proyecto, long totalTareas,
+                                                   Map<TaskStatus, Long> porEstado, long vencidas) {
+        return new ProjectSummaryResponse(proyecto.getId(), proyecto.getName(),
+                totalTareas, porEstado, vencidas);
+    }
 }
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index b3e9d0f..0376ab5 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,9 +1,12 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
+import com.taskflow.mapper.ProjectMapper;
 import com.taskflow.model.Project;
 import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
 import com.taskflow.model.User;
 import com.taskflow.repository.ProjectRepository;
 import com.taskflow.repository.TaskRepository;
@@ -12,7 +15,9 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.EnumMap;
 import java.util.List;
+import java.util.Map;
 import java.util.Optional;
 
 /**
@@ -60,6 +65,25 @@ public class ProjectService {
         return taskRepository.findByProjectId(projectId);
     }
 
+    /** Resume las tareas del proyecto por estado y cuenta las que están vencidas. */
+    public ProjectSummaryResponse resumen(Project proyecto) {
+        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
+        for (TaskStatus estado : TaskStatus.values()) {
+            porEstado.put(estado, 0L);
+        }
+
+        long vencidas = 0;
+        for (Task tarea : tareas) {
+            porEstado.merge(tarea.getStatus(), 1L, Long::sum);
+            if (tarea.estaVencida()) {
+                vencidas++;
+            }
+        }
+
+        return ProjectMapper.aResumen(proyecto, tareas.size(), porEstado, vencidas);
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/main/java/com/taskflow/service/TaskService.java b/src/main/java/com/taskflow/service/TaskService.java
index 9f41f7c..ca1766a 100644
--- a/src/main/java/com/taskflow/service/TaskService.java
+++ b/src/main/java/com/taskflow/service/TaskService.java
@@ -112,6 +112,14 @@ public class TaskService {
                 .toList();
     }
 
+    /** Lista las tareas sin responsable ordenadas por fecha límite ascendente. */
+    public List<Task> sinResponsable() {
+        return repository.findAll().stream()
+                .filter(ReportService.SIN_ASIGNAR)
+                .sorted(TaskOrders.POR_FECHA)
+                .toList();
+    }
+
     /** Filtra las tareas por estado (?status=). '==' entre enums es seguro. */
     public List<Task> porEstado(TaskStatus status) {
         return repository.findAll().stream()
diff --git a/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
new file mode 100644
index 0000000..2e1fd58
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
@@ -0,0 +1,65 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ProjectController;
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.Map;
+import java.util.Optional;
+
+import static org.mockito.ArgumentMatchers.any;
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+@WebMvcTest(ProjectController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProjectSummaryControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
+        when(projectService.buscarPorId(2L))
+                .thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
+        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
+                2L, "App Móvil", 4,
+                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L), 1));
+
+        mockMvc.perform(get("/projects/2/summary"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$.projectId").value(2))
+                .andExpect(jsonPath("$.projectName").value("App Móvil"))
+                .andExpect(jsonPath("$.totalTasks").value(4))
+                .andExpect(jsonPath("$.byStatus.TODO").value(1))
+                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
+                .andExpect(jsonPath("$.byStatus.DONE").value(1))
+                .andExpect(jsonPath("$.overdue").value(1));
+    }
+
+    @Test
+    void getResumen_proyectoInexistente_devuelve404() throws Exception {
+        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());
+
+        mockMvc.perform(get("/projects/99/summary"))
+                .andExpect(status().isNotFound())
+                .andExpect(jsonPath("$.status").value(404));
+    }
+}
diff --git a/src/test/java/com/taskflow/slice/TaskControllerTest.java b/src/test/java/com/taskflow/slice/TaskControllerTest.java
index d44c2d7..fe02a41 100644
--- a/src/test/java/com/taskflow/slice/TaskControllerTest.java
+++ b/src/test/java/com/taskflow/slice/TaskControllerTest.java
@@ -26,6 +26,7 @@ import java.util.List;
 import java.util.Optional;
 
 import static org.hamcrest.Matchers.matchesPattern;
+import static org.hamcrest.Matchers.nullValue;
 import static org.mockito.ArgumentMatchers.any;
 import static org.mockito.ArgumentMatchers.eq;
 import static org.mockito.Mockito.doThrow;
@@ -102,6 +103,16 @@ class TaskControllerTest {
                 .andExpect(jsonPath("$[1].id").value(2));
     }
 
+    @Test
+    void getUnassignedTasks_retorna200ConIdYAssigneeNulo() throws Exception {
+        when(taskService.sinResponsable()).thenReturn(List.of(tareaSinResponsable(4L, "Sin responsable")));
+
+        mockMvc.perform(get("/tasks/unassigned"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$[0].id").value(4))
+                .andExpect(jsonPath("$[0].assigneeId").value(nullValue()));
+    }
+
     @Test
     void getTaskPorId_existente_retorna200ConElTitulo() throws Exception {
         when(taskService.buscarPorId(1L)).thenReturn(Optional.of(tarea(1L, "Diseñar esquema de BD", TaskStatus.TODO)));
@@ -212,4 +223,12 @@ class TaskControllerTest {
             throw new IllegalStateException("dato de prueba inválido", e);
         }
     }
+
+    private Task tareaSinResponsable(Long id, String title) {
+        try {
+            return new Task(id, title, "desc", TaskStatus.TODO, Priority.MED, 1L, null, null);
+        } catch (TaskValidationException e) {
+            throw new IllegalStateException("dato de prueba inválido", e);
+        }
+    }
 }
diff --git a/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
new file mode 100644
index 0000000..cf484ec
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
@@ -0,0 +1,68 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Project;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.ProjectRepository;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.repository.UserRepository;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.time.LocalDate;
+import java.util.List;
+import java.util.Map;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+@ExtendWith(MockitoExtension.class)
+class ProjectSummaryServiceTest {
+
+    @Mock
+    private ProjectRepository projectRepository;
+
+    @Mock
+    private TaskRepository taskRepository;
+
+    @Mock
+    private UserRepository userRepository;
+
+    @InjectMocks
+    private ProjectService service;
+
+    private final Project proyecto = new Project(1L, "Plataforma", "d", 1L, null);
+
+    @Test
+    void resumen_cuentaEstadosYVencidas() throws TaskValidationException {
+        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
+                tarea(1L, TaskStatus.TODO, LocalDate.now().minusDays(1)),
+                tarea(2L, TaskStatus.TODO, null),
+                tarea(3L, TaskStatus.IN_PROGRESS, null),
+                tarea(4L, TaskStatus.DONE, LocalDate.now().minusDays(1))));
+
+        assertEquals(new ProjectSummaryResponse(1L, "Plataforma", 4,
+                Map.of(TaskStatus.TODO, 2L, TaskStatus.IN_PROGRESS, 1L, TaskStatus.DONE, 1L), 1),
+                service.resumen(proyecto));
+    }
+
+    @Test
+    void resumen_proyectoSinTareas_todosLosConteosEnCero() {
+        when(taskRepository.findByProjectId(1L)).thenReturn(List.of());
+
+        assertEquals(new ProjectSummaryResponse(1L, "Plataforma", 0,
+                Map.of(TaskStatus.TODO, 0L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), 0),
+                service.resumen(proyecto));
+    }
+
+    private Task tarea(Long id, TaskStatus status, LocalDate dueDate) throws TaskValidationException {
+        return new Task(id, "Tarea " + id, "d", status, Priority.MED, 1L, 1L, dueDate);
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/TaskServiceTest.java b/src/test/java/com/taskflow/unit/TaskServiceTest.java
index b2191c2..ad4d152 100644
--- a/src/test/java/com/taskflow/unit/TaskServiceTest.java
+++ b/src/test/java/com/taskflow/unit/TaskServiceTest.java
@@ -154,6 +154,37 @@ class TaskServiceTest {
         }
     }
 
+    @Nested
+    @DisplayName("sinResponsable")
+    class SinResponsable {
+
+        @Test
+        void sinResponsable_filtraYOrdenaPorFechaConNulosAlFinal() throws TaskValidationException {
+            Task fechaDiezDias = tareaConFechaYAssignee(1L, "Fecha diez días",
+                    LocalDate.now().plusDays(10), null);
+            Task conResponsable = tareaConFechaYAssignee(2L, "Con responsable",
+                    LocalDate.now().plusDays(1), 5L);
+            Task sinFecha = tarea(3L, "Sin fecha", null);
+            Task fechaDosDias = tareaConFechaYAssignee(4L, "Fecha dos días",
+                    LocalDate.now().plusDays(2), null);
+            when(repository.findAll()).thenReturn(List.of(
+                    fechaDiezDias, conResponsable, sinFecha, fechaDosDias));
+
+            List<Task> resultado = service.sinResponsable();
+
+            assertEquals(List.of(4L, 1L, 3L), resultado.stream().map(Task::getId).toList());
+        }
+
+        @Test
+        void sinResponsable_sinTareasSinResponsable_devuelveListaVacia() {
+            when(repository.findAll()).thenReturn(List.of(
+                    tarea(1L, "Con responsable uno", 5L),
+                    tarea(2L, "Con responsable dos", 6L)));
+
+            assertEquals(List.of(), service.sinResponsable());
+        }
+    }
+
     @Nested
     @DisplayName("eliminar")
     class Eliminar {
@@ -192,4 +223,9 @@ class TaskServiceTest {
             throws TaskValidationException {
         return new Task(id, title, "desc", status, Priority.MED, PROYECTO, 5L, dueDate);
     }
+
+    private Task tareaConFechaYAssignee(Long id, String title, LocalDate dueDate, Long assigneeId)
+            throws TaskValidationException {
+        return new Task(id, title, "desc", TaskStatus.TODO, Priority.MED, PROYECTO, assigneeId, dueDate);
+    }
 }


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>7s</sub>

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


[cost: 1% used · $0.30 left]
````

</details>


---

<sub>11s</sub>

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

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\controller\\TaskController.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\TaskController.java`

<details>
<summary>142 lines</summary>

```
package com.taskflow.controller;

import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusUpdateRequest;
import com.taskflow.exception.ProjectNotFoundException;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
 * TaskController — la PUERTA HTTP de las tareas: CRUD completo, y la entidad Task NO sale por la
 * puerta: toda firma habla en DTOs (TaskRequest / TaskResponse).
 *
 * Contrato de responsabilidades: el controller traduce HTTP <-> dominio y delega. Además de
 * TaskService, inyecta ProjectService para el cableo Task↔Project (validar que el
 * proyecto exista al crear una tarea bajo su path).
 *
 * La checked TaskValidationException se declara con throws y SUBE al GlobalExceptionHandler (que la
 * mapea a 400). No se atrapa aquí porque tiene un handler global esperándola: una excepción se
 * maneja en la capa que PUEDE hacer algo con ella, y ésa es el advice.
 */
@RestController
@Tag(name = "Tasks", description = "CRUD de tareas: crear bajo un proyecto, leer, reemplazar, cambiar estado y borrar.")
public class TaskController {

    private final TaskService taskService;
    private final ProjectService projectService;

    public TaskController(TaskService taskService, ProjectService projectService) {
        this.taskService = taskService;
        this.projectService = projectService;
    }

    /** GET /tasks — todas o filtradas por ?status= / ?priority=. Devuelve TaskResponse. */
    @Operation(summary = "Lista tareas",
            description = "Todas las tareas, o filtradas por ?status= / ?priority=. Devuelve TaskResponse.")
    @GetMapping("/tasks")
    public List<TaskResponse> getTasks(
            @RequestParam(name = "status", required = false) TaskStatus status,
            @RequestParam(name = "priority", required = false) Priority priority) {
        List<Task> tareas;
        if (status != null) {
            tareas = taskService.porEstado(status);
        } else if (priority != null) {                 // mismo patrón que ?status=
            tareas = taskService.porPrioridad(priority);
        } else {
            tareas = taskService.listar();
        }
        return tareas.stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/overdue — tareas vencidas ordenadas por fecha límite ascendente. */
    @Operation(summary = "Lista tareas vencidas",
            description = "Devuelve las tareas vencidas, de la más antigua a la más reciente.")
    @GetMapping("/tasks/overdue")
    public List<TaskResponse> getOverdueTasks() {
        return taskService.vencidas().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/unassigned — tareas sin responsable ordenadas por fecha límite. */
    @Operation(summary = "Lista tareas sin responsable",
            description = "Devuelve las tareas sin responsable ordenadas por fecha límite ascendente.")
    @GetMapping("/tasks/unassigned")
    public List<TaskResponse> getUnassignedTasks() {
        return taskService.sinResponsable().stream().map(TaskMapper::aResponse).toList();
    }

    /** GET /tasks/{id} — 200 con TaskResponse, o 404 uniforme (orElseThrow -> advice). */
    @Operation(summary = "Obtiene una tarea por id",
            description = "200 con el TaskResponse; 404 uniforme si el id no existe.")
    @GetMapping("/tasks/{id}")
    public TaskResponse getTaskPorId(@PathVariable("id") Long id) {
        Task task = taskService.buscarPorId(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskMapper.aResponse(task);
    }

    /**
     * POST /projects/{projectId}/tasks — crea una tarea bajo un proyecto. 201 + header Location
     * apuntando a donde el recurso SE LEE (/tasks/{id}), no a la URL de creación. @Valid dispara Bean
     * Validation (400 si falla). Cableo: si el proyecto no existe -> 404 (ProjectNotFoundException).
     */
    @Operation(summary = "Crea una tarea dentro de un proyecto",
            description = "El proyecto debe existir (404 si no). La tarea nace en estado TODO.")
    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@PathVariable("projectId") Long projectId,
                                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {
        projectService.buscarPorId(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        Task creada = taskService.crear(request, projectId);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/tasks/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(location).body(TaskMapper.aResponse(creada));
    }

    /** PUT /tasks/{id} — reemplazo COMPLETO. 200 con TaskResponse; 404 si no existe. */
    @Operation(summary = "Reemplaza una tarea por completo",
            description = "Semántica PUT: conserva id, status y projectId; el resto viene del cuerpo.")
    @PutMapping("/tasks/{id}")
    public TaskResponse updateTask(@PathVariable("id") Long id,
                                   @Valid @RequestBody TaskRequest request)
            throws TaskValidationException {
        Task actualizada = taskService.reemplazar(id, request);
        return TaskMapper.aResponse(actualizada);
    }

    /** DELETE /tasks/{id} — 204 No Content; 404 uniforme si no existe (advice). */
    @Operation(summary = "Borra una tarea",
            description = "204 No Content; 404 uniforme si la tarea no existe.")
    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable("id") Long id) {
        taskService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /tasks/{id}/status — cambia SOLO el estado. 200 con TaskResponse; 404 si no existe; y
     * 422 si la regla de estado lo prohíbe (DONE sin assignee), vía TaskStateException.
     */
    @Operation(summary = "Cambia el estado de una tarea",
            description = "TODO/IN_PROGRESS/DONE. Pasar a DONE sin responsable responde 422.")
    @PatchMapping("/tasks/{id}/status")
    public TaskResponse patchStatus(@PathVariable("id") Long id,
                                    @Valid @RequestBody TaskStatusUpdateRequest request) {
        Task actualizada = taskService.cambiarStatus(id, request.status());
        return TaskMapper.aResponse(actualizada);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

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

<sub>11s</sub>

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

<sub>11s</sub>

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

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\service\\TaskService.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\service\TaskService.java`

<details>
<summary>126 lines</summary>

```
package com.taskflow.service;

import com.taskflow.dto.TaskRequest;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.mapper.TaskMapper;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * TaskService — la capa de negocio de las tareas. Orquesta; las reglas viven en Task (título 3-120,
 * projectId obligatorio, dueDate no en el pasado al crear, no DONE sin assignee).
 *
 * Piezas clave:
 *   - crear(...) recibe el projectId del PATH (no un id fijo) y arma la entidad con el TaskMapper
 *     (que pasa por la factory Task.crear).
 *   - reemplazar (PUT), eliminar (DELETE) y cambiarStatus (PATCH); completar(...) DELEGA en
 *     cambiarStatus.
 *   - cambiarStatus TRADUCE la checked TaskValidationException que lanza setStatus a la unchecked
 *     TaskStateException -> el advice la mapea a 422. Sin tocar el dominio.
 *
 * La existencia del proyecto al crear (404) se valida en el controller (contra ProjectService): este
 * service no depende del repositorio de proyectos, y así el filtrado por proyecto vive solo en
 * ProjectService.tareasDe.
 */
@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    /**
     * Crea una tarea a partir del DTO de entrada y el projectId del PATH. El TaskMapper pasa por la
     * factory Task.crear (status=TODO, id=null, regla "dueDate no en el pasado"); el repositorio le
     * asigna el id en save. La checked sube al advice si el título o la fecha no cumplen (-> 400).
     */
    public Task crear(TaskRequest request, Long projectId) throws TaskValidationException {
        Task nueva = TaskMapper.aEntidadNueva(request, projectId);
        return repository.save(nueva);
    }

    /**
     * Reemplazo COMPLETO (PUT): busca la tarea (404 si no existe), y arma una tarea rehidratada con el
     * MISMO id, conservando status y projectId actuales; el resto viene del request. save hace upsert.
     */
    public Task reemplazar(Long id, TaskRequest request) throws TaskValidationException {
        Task actual = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        Task reemplazo = TaskMapper.aReemplazo(id, actual.getStatus(), actual.getProjectId(), request);
        return repository.save(reemplazo);
    }

    /**
     * Elimina una tarea (DELETE): existe -> borra (204 en el controller); no existe -> TaskNotFound
     * -> el advice responde 404. El findById previo hace explícito el "no existe" (vía Optional).
     */
    public void eliminar(Long id) {
        repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        repository.deleteById(id);
    }

    /**
     * Cambia el estado (PATCH): busca la tarea (404 si no existe) y aplica setStatus, que puede lanzar
     * la CHECKED TaskValidationException por la regla "no DONE sin assignee". La CAPTURA y la TRADUCE
     * a la unchecked TaskStateException -> el advice la mapea a 422. El dominio (setStatus) no se toca.
     */
    public Task cambiarStatus(Long id, TaskStatus nuevoStatus) {
        Task task = repository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        try {
            task.setStatus(nuevoStatus);
        } catch (TaskValidationException e) {
            throw new TaskStateException(e.getMessage());
        }
        return repository.save(task);
    }

    /**
     * Completa una tarea (la pasa a DONE). DELEGA en cambiarStatus(id, DONE): un
     * solo camino para "cambiar de estado", que además hereda la traducción a 422.
     */
    public Task completar(Long id) {
        return cambiarStatus(id, TaskStatus.DONE);
    }

    /**
     * Lista todas las tareas ordenadas con la estrategia POR_URGENCIA (reuso LITERAL de la Strategy de
     * TaskOrders): vencidas primero, luego prioridad HIGH->LOW, luego fecha ascendente (nulls al final).
     */
    public List<Task> listar() {
        return repository.findAll().stream()
                .sorted(TaskOrders.POR_URGENCIA)
                .toList();
    }

    /** Lista solo tareas vencidas, de la más antigua a la más reciente. */
    public List<Task> vencidas() {
        return repository.findAll().stream()
                .filter(Task::estaVencida)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Lista las tareas sin responsable ordenadas por fecha límite ascendente. */
    public List<Task> sinResponsable() {
        return repository.findAll().stream()
                .filter(ReportService.SIN_ASIGNAR)
                .sorted(TaskOrders.POR_FECHA)
                .toList();
    }

    /** Filtra las tareas por estado (?status=). '==' entre enums es seguro. */
    public List<Task> porEstado(TaskStatus status) {
        return repository.findAll().stream()
                .filter(t -> t.getStatus() == status)
                .toList();
    }

    /** Busca una tarea por id: delega en el repositorio y deja subir el Optional TAL CUAL. */
    public Optional<Task> buscarPorId(Long id) {
        return repository.findById(id);
    }

    /** Filtro por prioridad (?priority=): MISMO patrón que porEstado. */
    public List<Task> porPrioridad(Priority priority) {
        return repository.findAll().stream()
                .filter(t -> t.getPriority() == priority)
                .toList();
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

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

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\test\\java\\com\\taskflow\\slice\\TaskControllerTest.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java`

<details>
<summary>201 lines</summary>

```
package com.taskflow.slice;

import com.taskflow.controller.TaskController;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.security.JwtAuthenticationFilter;
import com.taskflow.service.ProjectService;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TaskControllerTest — SLICE web. El CRUD no necesita un @SpringBootTest lento: le basta
 * @WebMvcTest. Aquí NO se levanta JPA, ni el seeder, ni la seguridad real: solo la
 * capa web (controller + advice + Jackson + validación). El service es un @MockitoBean.
 *
 * Las 3 anotaciones CLAVE del slice:
 *   1. @WebMvcTest(TaskController.class) -> levanta SOLO la capa web de este controller.
 *   2. @MockitoBean del/los service(s) -> el colaborador ausente, programado con when(...).
 *   3. @AutoConfigureMockMvc(addFilters = false) -> la seguridad NO se prueba en el slice: se prueba
 *      donde vive, en integration/. Sin esto, el slice aplica la seguridad default de Boot y TODO da 401.
 *
 * Tropiezo típico: el slice ESCANEA los Filter @Component, y JwtAuthenticationFilter arrastra
 * JwtService/JpaUserDetailsService al contexto -> "No qualifying bean of type 'JwtService'". Solución:
 * @MockitoBean JwtAuthenticationFilter (se mockea el filtro para que el slice no cargue sus dependencias).
 *
 * @Mock vs @MockitoBean: aquí HAY contexto Spring -> @MockitoBean (sustituye un bean). En
 * unit/ NO hay Spring -> @Mock. Regla mecánica: ¿la clase tiene una anotación @...Test de Spring? -> bean.
 *
 * Aquí no hay token: ningún filtro lo exige (addFilters = false).
 */
@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private ProjectService projectService;   // TaskController también inyecta ProjectService (cableo Task<->Project)

    // Sin esto: el slice intenta construir el Filter @Component real -> No qualifying bean 'JwtService'.
    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    // ==================== GET (contra el stub del service, no una semilla) ====================

    @Test
    void getTasks_sinFiltro_retorna200YLista() throws Exception {
        when(taskService.listar()).thenReturn(List.of(
                tarea(1L, "Primera", TaskStatus.TODO),
                tarea(2L, "Segunda", TaskStatus.IN_PROGRESS)));

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Primera"));
    }

    @Test
    void getOverdueTasks_retorna200ConTareasEnOrden() throws Exception {
        when(taskService.vencidas()).thenReturn(List.of(
                tareaConFecha(1L, "Más vencida", LocalDate.now().minusDays(3)),
                tareaConFecha(2L, "Menos vencida", LocalDate.now().minusDays(1))));

        mockMvc.perform(get("/tasks/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2));
    }

    @Test
    void getUnassignedTasks_retorna200ConIdYAssigneeNulo() throws Exception {
        when(taskService.sinResponsable()).thenReturn(List.of(tareaSinResponsable(4L, "Sin responsable")));

        mockMvc.perform(get("/tasks/unassigned"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(4))
                .andExpect(jsonPath("$[0].assigneeId").value(nullValue()));
    }

    @Test
    void getTaskPorId_existente_retorna200ConElTitulo() throws Exception {
        when(taskService.buscarPorId(1L)).thenReturn(Optional.of(tarea(1L, "Diseñar esquema de BD", TaskStatus.TODO)));

        mockMvc.perform(get("/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Diseñar esquema de BD"))
                .andExpect(jsonPath("$.projectId").value(1));
    }

    @Test
    void getTaskPorId_inexistente_retorna404() throws Exception {
        // El service dice "no está" (Optional vacío); el controller lanza -> el advice (SÍ vive en el slice) responde 404.
        when(taskService.buscarPorId(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/tasks/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ==================== Escritura (la validación y el advice SÍ viven en el slice) ====================

    @Test
    void postTask_valida_devuelve201ConLocation() throws Exception {
        when(projectService.buscarPorId(1L)).thenReturn(Optional.of(new Project(1L, "P", "d", 1L, null)));
        when(taskService.crear(any(), eq(1L)))
                .thenReturn(tareaCon(10L, "Redactar el informe trimestral", TaskStatus.TODO, 1L));

        String body = """
                {
                  "title": "Redactar el informe trimestral",
                  "description": "Con las métricas del quarter",
                  "priority": "HIGH",
                  "assigneeId": 1,
                  "dueDate": "2099-12-31"
                }
                """;

        mockMvc.perform(post("/projects/1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/tasks/\\d+")))
                .andExpect(jsonPath("$.title").value("Redactar el informe trimestral"))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    /**
     * Frontera de la API, ESPEJO del parametrizado de dominio (TaskValidationTest): títulos que
     * violan @NotBlank/@Size -> 400. La validación de forma vive en el slice; ni siquiera se llama al
     * service. 0 -> vacío; 1,2 -> cortos; 121 -> largo.
     */
    @ParameterizedTest(name = "título de longitud {0} → 400")
    @ValueSource(ints = {0, 1, 2, 121})
    void postTask_tituloInvalido_devuelve400(int longitud) throws Exception {
        String titulo = "a".repeat(longitud);
        String body = """
                { "title": "%s", "priority": "LOW" }
                """.formatted(titulo);

        mockMvc.perform(post("/projects/1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchStatus_sinAssignee_devuelve422() throws Exception {
        // El service (mockeado) traduce la regla a TaskStateException; el advice la mapea a 422.
        when(taskService.cambiarStatus(6L, TaskStatus.DONE))
                .thenThrow(new TaskStateException("No se puede marcar DONE sin responsable."));

        mockMvc.perform(patch("/tasks/6/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"status\": \"DONE\" }"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void deleteTask_inexistente_devuelve404() throws Exception {
        // eliminar es void -> doThrow(...).when(...) para simular el "no existe".
        doThrow(new TaskNotFoundException(999L)).when(taskService).eliminar(999L);

        mockMvc.perform(delete("/tasks/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ---- helpers de datos (reales, no mocks) ----

    private Task tarea(Long id, String title, TaskStatus status) {
        return tareaCon(id, title, status, 1L);
    }

    private Task tareaCon(Long id, String title, TaskStatus status, Long projectId) {
        try {
            return new Task(id, title, "desc", status, Priority.MED, projectId, 1L, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }

    private Task tareaConFecha(Long id, String title, LocalDate dueDate) {
        try {
            return new Task(id, title, "desc", TaskStatus.IN_PROGRESS, Priority.MED, 1L, 1L, dueDate);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }

    private Task tareaSinResponsable(Long id, String title) {
        try {
            return new Task(id, title, "desc", TaskStatus.TODO, Priority.MED, 1L, null, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>11s</sub>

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

<sub>11s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\test\\java\\com\\taskflow\\unit\\TaskServiceTest.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\unit\TaskServiceTest.java`

<details>
<summary>192 lines</summary>

```
package com.taskflow.unit;

import com.taskflow.dto.TaskRequest;
import com.taskflow.exception.TaskNotFoundException;
import com.taskflow.exception.TaskStateException;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.TaskRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TaskServiceTest — UNIT PURO con Mockito: aquí NO arranca Spring — la clase corre en MILISEGUNDOS.
 *
 * Por qué Mockito: TaskRepository es una interfaz cuya única implementación es un proxy de Spring Data
 * respaldado por una BD. Un *fake* en memoria (rápido y determinista) también sería legítimo, pero no
 * existe: para probar el service EN AISLAMIENTO no hay implementación de juguete que instanciar
 * -> por eso existe Mockito: el mock SUSTITUYE al fake cuando el colaborador real exige infraestructura.
 *
 * Reglas aplicadas:
 *   - @ExtendWith(MockitoExtension.class): sin ella, @Mock queda null.
 *   - Los DATOS (Task) se construyen DE VERDAD con el constructor de rehidratación; SOLO el COLABORADOR
 *     (el repository) se mockea.
 *   - MockitoExtension corre en strict-stubs: un when(...) que ningún camino usa FALLA la clase
 *     (UnnecessaryStubbingException) -> aquí cada stub tiene propósito.
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository repository;

    @InjectMocks
    private com.taskflow.service.TaskService service;

    private static final Long PROYECTO = 1L;

    @Nested
    @DisplayName("crear")
    class Crear {

        @Test
        void crear_valida_delegaEnSaveYDevuelveTareaConId() throws TaskValidationException {
            // El request pasa por TaskMapper.aEntidadNueva -> Task.crear (status=TODO, id=null). El
            // repositorio, mockeado, "devuelve" una tarea YA con id (lo que la BD real haría en save).
            TaskRequest request = new TaskRequest("Redactar informe", "desc", Priority.HIGH, 5L, null);
            Task tareaConId = new Task(99L, "Redactar informe", "desc",
                    TaskStatus.TODO, Priority.HIGH, PROYECTO, 5L, null);
            when(repository.save(any(Task.class))).thenReturn(tareaConId);

            Task creada = service.crear(request, PROYECTO);

            assertNotNull(creada.getId());
            assertEquals(99L, creada.getId());
        }

        @Test
        @DisplayName("thenThrow: el mock simula una BD caída — lo que el colaborador real no te da nunca")
        void crear_conBdCaida_propagaLaExcepcion() {
            // thenThrow: con la BD real NO puedes provocar una caída a demanda; el mock sí.
            TaskRequest request = new TaskRequest("Tarea válida", "desc", Priority.MED, 5L, null);
            when(repository.save(any(Task.class)))
                    .thenThrow(new RuntimeException("Conexión a la BD perdida"));

            assertThrows(RuntimeException.class, () -> service.crear(request, PROYECTO));
        }
    }

    @Nested
    @DisplayName("cambiarStatus")
    class CambiarStatus {

        @Test
        void cambiarStatus_conAssignee_guardaDone() {
            // El dato se construye REAL (constructor de rehidratación), con assignee -> SÍ puede pasar a
            // DONE. Solo el repository (colaborador) se mockea.
            Task tareaConAssignee = tarea(1L, "Con responsable", 5L);
            when(repository.findById(1L)).thenReturn(Optional.of(tareaConAssignee));
            when(repository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

            service.cambiarStatus(1L, TaskStatus.DONE);

            // ArgumentCaptor: capturar el Task que VIAJÓ a save. El retorno no basta cuando lo que
            // importa es el OBJETO MUTADO que se persistió.
            ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
            verify(repository).save(captor.capture());
            assertEquals(TaskStatus.DONE, captor.getValue().getStatus());
        }

        @Test
        void cambiarStatus_idInexistente_lanzaTaskNotFoundException() {
            when(repository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(TaskNotFoundException.class,
                    () -> service.cambiarStatus(999L, TaskStatus.DONE));
            // No se llegó a guardar nada.
            verify(repository, never()).save(any(Task.class));
        }

        @Test
        void cambiarStatus_sinAssignee_lanzaTaskStateExceptionYNoGuarda() {
            // Sin assignee, setStatus(DONE) lanza la checked; cambiarStatus la TRADUCE a TaskStateException.
            // La traducción, probada EN AISLAMIENTO (sin HTTP, sin BD).
            Task sinAssignee = tarea(2L, "Sin responsable", null);
            when(repository.findById(2L)).thenReturn(Optional.of(sinAssignee));

            assertThrows(TaskStateException.class,
                    () -> service.cambiarStatus(2L, TaskStatus.DONE));
            // El never() es el assert más valioso del bloque: la regla PROHIBIÓ persistir.
            verify(repository, never()).save(any(Task.class));
        }
    }

    @Nested
    @DisplayName("vencidas")
    class Vencidas {

        @Test
        void vencidas_devuelveSoloLasVencidasEnOrdenDeFecha() throws TaskValidationException {
            Task masVencida = tareaConFecha(1L, "Más vencida", TaskStatus.IN_PROGRESS,
                    LocalDate.now().minusDays(3));
            Task menosVencida = tareaConFecha(2L, "Menos vencida", TaskStatus.TODO,
                    LocalDate.now().minusDays(1));
            Task terminada = tareaConFecha(3L, "Terminada", TaskStatus.DONE,
                    LocalDate.now().minusDays(5));
            Task sinFecha = tareaConFecha(4L, "Sin fecha", TaskStatus.TODO, null);
            when(repository.findAll()).thenReturn(List.of(
                    menosVencida, sinFecha, terminada, masVencida));

            List<Task> resultado = service.vencidas();

            assertEquals(List.of(1L, 2L), resultado.stream().map(Task::getId).toList());
        }
    }

    @Nested
    @DisplayName("sinResponsable")
    class SinResponsable {

        @Test
        void sinResponsable_filtraYOrdenaPorFechaConNulosAlFinal() throws TaskValidationException {
            Task fechaDiezDias = tareaConFechaYAssignee(1L, "Fecha diez días",
                    LocalDate.now().plusDays(10), null);
            Task conResponsable = tareaConFechaYAssignee(2L, "Con responsable",
                    LocalDate.now().plusDays(1), 5L);
            Task sinFecha = tarea(3L, "Sin fecha", null);
            Task fechaDosDias = tareaConFechaYAssignee(4L, "Fecha dos días",
                    LocalDate.now().plusDays(2), null);
            when(repository.findAll()).thenReturn(List.of(
                    fechaDiezDias, conResponsable, sinFecha, fechaDosDias));

            List<Task> resultado = service.sinResponsable();

            assertEquals(List.of(4L, 1L, 3L), resultado.stream().map(Task::getId).toList());
        }

        @Test
        void sinResponsable_sinTareasSinResponsable_devuelveListaVacia() {
            when(repository.findAll()).thenReturn(List.of(
                    tarea(1L, "Con responsable uno", 5L),
                    tarea(2L, "Con responsable dos", 6L)));

            assertEquals(List.of(), service.sinResponsable());
        }
    }

    @Nested
    @DisplayName("eliminar")
    class Eliminar {

        @Test
        void eliminar_existente_llamaDeleteById() {
            Task existente = tarea(1L, "Borrable", 5L);
            when(repository.findById(1L)).thenReturn(Optional.of(existente));

            service.eliminar(1L);

            // verify sobre una operación MUDA (void): el estado no lo delata, la interacción sí.
            verify(repository).deleteById(1L);
        }

        @Test
        void eliminar_inexistente_lanzaTaskNotFoundExceptionYNoBorra() {
            when(repository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(TaskNotFoundException.class, () -> service.eliminar(999L));
            // never() + anyLong(): NO se borró nada. (Regla "todos matchers o ninguno": aquí anyLong()).
            verify(repository, never()).deleteById(anyLong());
        }
    }

    /** Fabrica una Task de rehidratación REAL (dato, no mock). assigneeId null = sin responsable. */
    private Task tarea(Long id, String title, Long assigneeId) {
        try {
            return new Task(id, title, "desc", TaskStatus.TODO, Priority.MED, PROYECTO, assigneeId, null);
        } catch (TaskValidationException e) {
            throw new IllegalStateException("dato de prueba inválido", e);
        }
    }

    private Task tareaConFecha(Long id, String title, TaskStatus status, LocalDate dueDate)
            throws TaskValidationException {
        return new Task(id, title, "desc", status, Priority.MED, PROYECTO, 5L, dueDate);
    }

    private Task tareaConFechaYAssignee(Long id, String title, LocalDate dueDate, Long assigneeId)
            throws TaskValidationException {
        return new Task(id, title, "desc", TaskStatus.TODO, Priority.MED, PROYECTO, assigneeId, dueDate);
    }
}


[cost: 1% used · $0.30 left]
```

</details>


---

<sub>22s</sub>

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


[cost: 2% used · $0.29 left]
```

</details>


---

<sub>22s</sub>

### `rg`

**estaVencida|SIN\_ASIGNAR|SIN\_TOKEN|unauthorized|Unauthenticated|401**

`"estaVencida|SIN_ASIGNAR|SIN_TOKEN|unauthorized|Unauthenticated|401" in *.java (src)`

<details>
<summary>62 matches</summary>

```
[grep content: 49 matches across 19 file(s) under C:/Users/52555/taskflow-copilot-JavaPEGAdev/src; delimited groups]

main/java/com/taskflow/advice/GlobalExceptionHandler.java:103:      * 401 — credenciales inválidas en el login. El AuthenticationManager lanza

main/java/com/taskflow/config/SecurityConfig.java (11 match(es)):
  64:                 // anyRequest().authenticated() -> 401, y el navegador cancela la peticion real.
  72:                         // /error no estaba permitido, y el resultado era un 401 "No autenticado" para
  80:                         // .authenticated() devuelve 401 hasta para "/" y el navegador no
  90:                         // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
  95:                         // Todo lo demás exige autenticación (sin token -> 401).
  99:                 // Sin este entry point, el anónimo recibiría 403; lo forzamos a 401 JSON (la
  100:                 // distinción 401 vs 403 depende de esto).
  150:      * Entry point: responde 401 JSON cuando un request SIN autenticación toca un endpoint
  151:      * protegido. "No sé quién eres" -> 401 (autenticación), distinto del 403 (autorización).
  158:             response.getWriter().write("{\"status\":401,\"message\":\"No autenticado: falta un token válido.\"}");
  164:      * (la regla @PreAuthorize del owner al borrar un proyecto ajeno). Distinto del 401.

main/java/com/taskflow/config/OpenApiConfig.java (2 match(es)):
  19:  * protegido desde ahí devolvía 401 y no había forma de arreglarlo desde la propia página. Había
  68:                 + "duplicado y todo responde 401.")

test/java/com/taskflow/slice/ProjectControllerTest.java:39:  * La seguridad (owner/ADMIN en el DELETE, 401/403) NO se prueba aquí: vive en integration/SecurityRulesTest

test/java/com/taskflow/slice/TaskControllerTest.java:51:  *      donde vive, en integration/. Sin esto, el slice aplica la seguridad default de Boot y TODO da 401.

test/java/com/taskflow/integration/AuthControllerTest.java (2 match(es)):
  91:     void login_passwordMalo_devuelve401() throws Exception {
  100:                 .andExpect(jsonPath("$.status").value(401));

main/java/com/taskflow/service/TaskService.java (2 match(es)):
  110:                 .filter(Task::estaVencida)
  118:                 .filter(ReportService.SIN_ASIGNAR)

main/java/com/taskflow/service/TaskOrders.java (3 match(es)):
  39:      *   1) las VENCIDAS primero (estaVencida() == true antes que false),
  44:      * reverseOrder() deja HIGH primero. Y reverseOrder() sobre el boolean de estaVencida() deja
  48:             Comparator.comparing(Task::estaVencida, Comparator.reverseOrder())

main/java/com/taskflow/service/ReportService.java (3 match(es)):
  45:     public static final Predicate<Task> SIN_ASIGNAR = t -> t.getAssigneeId() == null;
  104:                 .filter(SIN_ASIGNAR.negate())
  111:                 .filter(SIN_ASIGNAR)

main/java/com/taskflow/service/ProjectService.java:79:             if (tarea.estaVencida()) {

main/java/com/taskflow/dto/auth/LoginRequest.java:8:  * AuthenticationManager. Credenciales malas -> BadCredentialsException -> 401 vía el advice.

main/java/com/taskflow/service/AuthService.java (2 match(es)):
  26:  * credenciales malas -> BadCredentialsException (401 vía advice). Si pasan, emite el JWT.
  58:      * si las credenciales fallan lanza BadCredentialsException (401). Si pasan, el principal es el

test/java/com/taskflow/integration/InfoControllerTest.java (2 match(es)):
  21:  * anyRequest().authenticated() y responde 401 -> el test ROJO obliga a añadir el permitAll (TDD
  36:         // SIN header Authorization: /info debe ser público (permitAll). Si falta la regla -> 401 y el test cae.

main/java/com/taskflow/controller/ProjectController.java:134:      * es owner -> 403 (la API SÍ sabe quién es, por eso 403 y no 401). Proyecto inexistente ->

main/java/com/taskflow/model/Task.java (2 match(es)):
  152:     public boolean estaVencida() {
  261:                 + (estaVencida() ? " *VENCIDA*" : "")

main/java/com/taskflow/security/JwtAuthenticationFilter.java (5 match(es)):
  28:  * corrupto se atrapa AQUÍ con try/catch y se responde 401 a mano — si no, el parser lanzaría y el
  29:  * usuario vería un 500 en vez del 401 que corresponde.
  48:         //    la cadena decida (los endpoints públicos como /auth/** siguen; los protegidos darán 401).
  75:             // Respondemos 401 JSON aquí mismo y CORTAMOS la cadena (no llamamos chain.doFilter).
  79:             response.getWriter().write("{\"status\":401,\"message\":\"Token inválido o expirado.\"}");

main/java/com/taskflow/controller/InfoController.java:22:  * anyRequest().authenticated() y responde 401 sin token — el curl del deploy fallaría. El test de

main/java/com/taskflow/controller/AuthController.java:53:     /** POST /auth/login — 200 con AuthResponse(token). Credenciales malas -> 401 (advice). */

test/java/com/taskflow/integration/SecurityRulesTest.java (7 match(es)):
  26:  * Cierra la tabla 401 vs 403 con evidencia (sin token 401; con token 200; luis no-owner 403; owner/admin
  52:      * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
  55:     @ParameterizedTest(name = "GET {0} sin token → 401")
  57:     void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
  71:         // luis (USER) no es owner del proyecto 1 (es de ana) ni ADMIN -> 403 (NO 401: la API sabe quién es).
  93:      * JWT; el try/catch del filtro responde 401 (no 500).
  96:     void getProjects_conTokenManipulado_devuelve401() throws Exception {

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>22s</sub>

### `glob`

**src/test/java/com/taskflow/\*\*/\*Security\*Test.java**

`"src/test/java/com/taskflow/**/*Security*Test.java"`

```
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\integration\SecurityRulesTest.java

[cost: 2% used · $0.29 left]
```


---

<sub>22s</sub>

### `rg`

**getResumen|summary|unassigned|sinResponsable|byStatus**

`"getResumen|summary|unassigned|sinResponsable|byStatus" in *.java (src)`

<details>
<summary>49 matches</summary>

```
[grep content: 41 matches across 9 file(s) under C:/Users/52555/taskflow-copilot-JavaPEGAdev/src; delimited groups]

main/java/com/taskflow/controller/TaskController.java (11 match(es)):
  58:     @Operation(summary = "Lista tareas",
  76:     @Operation(summary = "Lista tareas vencidas",
  83:     /** GET /tasks/unassigned — tareas sin responsable ordenadas por fecha límite. */
  84:     @Operation(summary = "Lista tareas sin responsable",
  86:     @GetMapping("/tasks/unassigned")
  88:         return taskService.sinResponsable().stream().map(TaskMapper::aResponse).toList();
  92:     @Operation(summary = "Obtiene una tarea por id",
  106:     @Operation(summary = "Crea una tarea dentro de un proyecto",
  123:     @Operation(summary = "Reemplaza una tarea por completo",
  134:     @Operation(summary = "Borra una tarea",
  146:     @Operation(summary = "Cambia el estado de una tarea",

main/java/com/taskflow/controller/ProjectController.java (10 match(es)):
  51:     @Operation(summary = "Lista todos los proyectos",
  61:     @Operation(summary = "Obtiene un proyecto por id",
  70:     /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si no existe el proyecto. */
  71:     @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
  73:     @GetMapping("/projects/{id}/summary")
  74:     public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
  85:     @Operation(summary = "Lista las tareas de un proyecto",
  105:     @Operation(summary = "Crea un proyecto",
  119:     @Operation(summary = "Reemplaza un proyecto",
  137:     @Operation(summary = "Borra un proyecto y sus tareas",

test/java/com/taskflow/slice/TaskControllerTest.java (2 match(es)):
  108:         when(taskService.sinResponsable()).thenReturn(List.of(tareaSinResponsable(4L, "Sin responsable")));
  110:         mockMvc.perform(get("/tasks/unassigned"))

test/java/com/taskflow/slice/ProjectSummaryControllerTest.java (7 match(es)):
  39:     void getResumen_proyectoExistente_devuelve200ConCadaCampo() throws Exception {
  46:         mockMvc.perform(get("/projects/2/summary"))
  51:                 .andExpect(jsonPath("$.byStatus.TODO").value(1))
  52:                 .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
  53:                 .andExpect(jsonPath("$.byStatus.DONE").value(1))
  58:     void getResumen_proyectoInexistente_devuelve404() throws Exception {
  61:         mockMvc.perform(get("/projects/99/summary"))

main/java/com/taskflow/controller/InfoController.java:36:     @Operation(summary = "Nombre y versión del servicio",

main/java/com/taskflow/controller/AuthController.java (3 match(es)):
  45:     @Operation(summary = "Registra un usuario",
  55:     @Operation(summary = "Autentica y devuelve un JWT",
  66:     @Operation(summary = "Datos del usuario autenticado",

test/java/com/taskflow/unit/TaskServiceTest.java (5 match(es)):
  158:     @DisplayName("sinResponsable")
  162:         void sinResponsable_filtraYOrdenaPorFechaConNulosAlFinal() throws TaskValidationException {
  173:             List<Task> resultado = service.sinResponsable();
  179:         void sinResponsable_sinTareasSinResponsable_devuelveListaVacia() {
  184:             assertEquals(List.of(), service.sinResponsable());

main/java/com/taskflow/service/TaskService.java:116:     public List<Task> sinResponsable() {

main/java/com/taskflow/dto/ProjectSummaryResponse.java:11:         Map<TaskStatus, Long> byStatus,

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\config\\SecurityConfig.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\config\SecurityConfig.java (lines 50-110)`

<details>
<summary>61 lines</summary>

```
     * La SecurityFilterChain. ORDEN de los matchers: de lo específico a lo general, y
     * anyRequest().authenticated() SIEMPRE al final (declararlo antes de un permitAll ->
     * IllegalStateException y la app NI ARRANCA).
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF deshabilitado: protege apps con SESIÓN/cookies (un atacante forja requests que
                // viajan con tu cookie). Con token en header no hay cookie que forjar. En una app
                // server-side con sesión NO se deshabilita.
                .csrf(csrf -> csrf.disable())
                // CORS ANTES que todo lo demas: sin esto, un frontend servido en otro origen
                // (localhost:5173, :3000, :4200...) ni siquiera llega. El navegador manda primero
                // un OPTIONS de preflight, ese OPTIONS no lleva token, cae en
                // anyRequest().authenticated() -> 401, y el navegador cancela la peticion real.
                // El sintoma que ve quien programa el front es un error de CORS que no menciona
                // autenticacion por ningun lado. Con .cors(), Spring Security atiende el preflight
                // ANTES de la cadena de autenticacion.
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(auth -> auth
                        // ERROR primero, y no es un detalle: cuando Spring no encuentra un handler
                        // responde 404 y REENVIA a /error. Ese reenvio vuelve a pasar por esta cadena,
                        // /error no estaba permitido, y el resultado era un 401 "No autenticado" para
                        // CUALQUIER ruta mal escrita. Quien se equivocaba en una letra de la URL se
                        // ponia a arreglar su login, que no era el problema. Permitiendo el dispatch
                        // de ERROR, el codigo real (404) llega intacto al cliente.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // La UI estática (index.html, register.html,
                        // projects.html, project.html, help.html y sus css/js), que vive
                        // en src/main/resources/static/. Sin esta línea, anyRequest()
                        // .authenticated() devuelve 401 hasta para "/" y el navegador no
                        // llega ni a pintar el login: la UI no se puede servir desde aquí.
                        // Solo GET, y solo la raíz o rutas con extensión — el API no usa
                        // extensiones, así que no hay forma de que choquen.
                        .requestMatchers(HttpMethod.GET,
                                "/", "/*.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
                        // Público: login/registro y las herramientas de doc/consola.
                        .requestMatchers("/auth/**").permitAll()
                        // /info: metadatos del servicio (nombre + versión) — PÚBLICO para el smoke
                        // test de un despliegue (curl http://<host>:8080/info). Sin esta línea
                        // heredaría anyRequest().authenticated() -> 401 sin token, y el smoke test
                        // no podría distinguir "no desplegado" de "desplegado y pidiendo login".
                        .requestMatchers("/info").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        // Todo lo demás exige autenticación (sin token -> 401).
                        .anyRequest().authenticated())
                // Stateless: el servidor no guarda sesión; cada request se autoexplica con su token.
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Sin este entry point, el anónimo recibiría 403; lo forzamos a 401 JSON (la
                // distinción 401 vs 403 depende de esto).
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint(restAuthenticationEntryPoint())
                        .accessDeniedHandler(restAccessDeniedHandler()))
                // La consola H2 se pinta en un <frame>: permitir same-origin para que no salga en blanco.
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                // Nuestro filtro JWT ANTES del de user/password: si hay Bearer válido, ya deja autenticado.
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }


[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\test\\java\\com\\taskflow\\integration\\SecurityRulesTest.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\integration\SecurityRulesTest.java (lines 40-75)`

<details>
<summary>34 lines</summary>

```
        String body = """
                { "username": "%s", "password": "%s" }
                """.formatted(username, password);
        String json = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    /**
     * Rutas protegidas SIN token -> 401, en un solo parametrizado. Cada ruta
     * es un test independiente en el reporte; añadir una ruta protegida = añadir un string, no un método.
     */
    @ParameterizedTest(name = "GET {0} sin token → 401")
    @ValueSource(strings = {"/projects", "/tasks", "/projects/1/tasks"})
    void rutaProtegida_sinToken_devuelve401(String ruta) throws Exception {
        mockMvc.perform(get(ruta))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProjects_conTokenDeAna_devuelve200() throws Exception {
        String token = tokenDe("ana", "ana123");
        mockMvc.perform(get("/projects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void deleteProject_comoLuisNoOwner_devuelve403() throws Exception {
        // luis (USER) no es owner del proyecto 1 (es de ana) ni ADMIN -> 403 (NO 401: la API sabe quién es).
        String token = tokenDe("luis", "luis123");
        mockMvc.perform(delete("/projects/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `view`

**view the file at C:\\Users\\52555\\taskflow-copilot-JavaPEGAdev\\src\\main\\java\\com\\taskflow\\model\\Task.java.**

`C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\model\Task.java (lines 140-165)`

<details>
<summary>22 lines</summary>

```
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

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `rg`

**getResumen|summary|unassigned|sinResponsable|byStatus|@GetMapping**

`"getResumen|summary|unassigned|sinResponsable|byStatus|@GetMapping" (src\main\java\com\taskflow\controller\ProjectController.java)`

<details>
<summary>14 matches</summary>

```
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:51:    @Operation(summary = "Lista todos los proyectos",
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:53:    @GetMapping("/projects")
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:61:    @Operation(summary = "Obtiene un proyecto por id",
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:63:    @GetMapping("/projects/{id}")
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:70:    /** GET /projects/{id}/summary — resumen de tareas; 404 uniforme si no existe el proyecto. */
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:71:    @Operation(summary = "Obtiene el resumen de tareas de un proyecto",
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:73:    @GetMapping("/projects/{id}/summary")
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:74:    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:85:    @Operation(summary = "Lista las tareas de un proyecto",
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:87:    @GetMapping("/projects/{id}/tasks")
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:105:    @Operation(summary = "Crea un proyecto",
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:119:    @Operation(summary = "Reemplaza un proyecto",
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\main\java\com\taskflow\controller\ProjectController.java:137:    @Operation(summary = "Borra un proyecto y sus tareas",

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `rg`

**sinResponsable|unassigned|@Test|Nested**

`"sinResponsable|unassigned|@Test|Nested" (src\test\java\com\taskflow\slice\TaskControllerTest.java)`

<details>
<summary>11 matches</summary>

```
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:81:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:93:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:106:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:108:        when(taskService.sinResponsable()).thenReturn(List.of(tareaSinResponsable(4L, "Sin responsable")));
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:110:        mockMvc.perform(get("/tasks/unassigned"))
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:116:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:126:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:138:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:182:    @Test
C:\Users\52555\taskflow-copilot-JavaPEGAdev\src\test\java\com\taskflow\slice\TaskControllerTest.java:195:    @Test

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>25s</sub>

### `rg`

**sinResponsable|@Nested|@Test**

`"sinResponsable|@Nested|@Test" (src\test\java\com\taskflow\unit\TaskServiceTest.java)`

<details>
<summary>23 matches</summary>

```
[grep content: 20 matches across 1 file(s) under C:/Users/52555/taskflow-copilot-JavaPEGAdev/src/test/java/com/taskflow/unit; delimited groups]

TaskServiceTest.java (20 match(es)):
  59:     @Nested
  63:         @Test
  78:         @Test
  90:     @Nested
  94:         @Test
  111:         @Test
  121:         @Test
  135:     @Nested
  139:         @Test
  157:     @Nested
  158:     @DisplayName("sinResponsable")
  161:         @Test
  162:         void sinResponsable_filtraYOrdenaPorFechaConNulosAlFinal() throws TaskValidationException {
  173:             List<Task> resultado = service.sinResponsable();
  178:         @Test
  179:         void sinResponsable_sinTareasSinResponsable_devuelveListaVacia() {
  184:             assertEquals(List.of(), service.sinResponsable());
  188:     @Nested
  192:         @Test
  203:         @Test

[cost: 2% used · $0.29 left]
```

</details>


---

<sub>39s</sub>

### Copilot

| # | Gravedad | Archivo:línea | Punto de la checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Corregir | `TaskController.java:83-88`; `TaskService.java:116`; `TaskControllerTest.java:106-113`; `TaskServiceTest.java:157-184` | Alcance | El diff agrega `GET /tasks/unassigned` y su lógica y pruebas, que no forman parte de `specs/summary.md`. | Retirar esos cambios de este diff o separarlos en el cambio correspondiente. |
| 2 | Corregir | `TaskControllerTest.java:106-113`; `TaskServiceTest.java:157-184` | Tests existentes | No se borran ni desactivan pruebas previas, pero las nuevas pruebas de `/tasks/unassigned` se insertan en clases de test existentes, en vez de clases nuevas. | Moverlas a clases nuevas, si se conserva ese endpoint. |
| 3 | Sugerencia | `SecurityRulesTest.java:55-58` | Tests que prueban algo | La especificación exige 401 sin token, pero la ruta `/projects/{id}/summary` no está entre las rutas cubiertas por el test parametrizado. `SecurityConfig` sí protege las rutas restantes mediante `anyRequest().authenticated()`. | Añadir la ruta al caso de seguridad existente. |

**Casos sin test:** `GET /projects/2/summary` sin token → 401. Para el resumen, los casos 200 y 404 sí tienen pruebas; el conteo cubre los tres estados, el proyecto vacío y la regla de vencidas mediante `Task.estaVencida()`.

Veredicto: CAMBIOS PEDIDOS

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
