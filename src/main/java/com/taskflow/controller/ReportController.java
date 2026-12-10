package com.taskflow.controller;

import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Rutas HTTP de reportes. */
@RestController
@Tag(name = "Reports", description = "Reportes de avance de los proyectos.")
public class ReportController {

    private final ProjectService projectService;

    public ReportController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /reports/progress — avance de todos los proyectos. */
    @Operation(summary = "Obtiene el avance de todos los proyectos",
            description = "Devuelve el total y las tareas terminadas de cada proyecto, con su porcentaje de avance.")
    @GetMapping("/reports/progress")
    public List<ProjectProgressResponse> getProgress() {
        return projectService.progresoPorProyecto();
    }
}
