package com.taskflow.mapper;

import com.taskflow.dto.ProjectResponse;
import com.taskflow.dto.ProjectProgressResponse;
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

    /** Mapea los conteos calculados del proyecto a su DTO de avance. */
    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks,
                                                    long doneTasks, double percentDone) {
        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(),
                totalTasks, doneTasks, percentDone);
    }
}
