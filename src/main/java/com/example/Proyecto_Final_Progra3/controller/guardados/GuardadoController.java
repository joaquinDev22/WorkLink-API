package com.example.Proyecto_Final_Progra3.controller.guardados;

import com.example.Proyecto_Final_Progra3.dto.responsedto.GuardadosResponseDTO;
import com.example.Proyecto_Final_Progra3.service.guardados.IGuardadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/guardados")
@RequiredArgsConstructor
@Tag(name = "Guardados", description = "RF37: vacantes y proyectos freelance guardados para revisar más tarde.")
public class GuardadoController {

    private final IGuardadoService guardadoService;

    @Operation(summary = "Mis guardados", description = "Vacantes activas y proyectos que guardó el usuario autenticado, del más reciente al más antiguo.")
    @GetMapping("/me")
    public ResponseEntity<GuardadosResponseDTO> listarMios(Authentication authentication) {
        return ResponseEntity.ok(guardadoService.listarMios(authentication.getName()));
    }

    @Operation(summary = "IDs de mis guardados", description = "Solo los identificadores, para marcar los guardados en los catálogos.")
    @GetMapping("/me/ids")
    public ResponseEntity<Map<String, List<Integer>>> idsMios(Authentication authentication) {
        return ResponseEntity.ok(guardadoService.idsMios(authentication.getName()));
    }

    @Parameter(name = "vacanteId", description = "Identificador de la vacante", example = "1")
    @Operation(summary = "Guardar vacante", description = "Solo postulantes o freelancers. Si ya estaba guardada no hace nada.")
    @PutMapping("/vacantes/{vacanteId}")
    public ResponseEntity<Void> guardarVacante(@PathVariable Integer vacanteId, Authentication authentication) {
        guardadoService.guardarVacante(authentication.getName(), vacanteId);
        return ResponseEntity.noContent().build();
    }

    @Parameter(name = "vacanteId", description = "Identificador de la vacante", example = "1")
    @Operation(summary = "Quitar vacante guardada", description = "Si no estaba guardada no hace nada.")
    @DeleteMapping("/vacantes/{vacanteId}")
    public ResponseEntity<Void> quitarVacante(@PathVariable Integer vacanteId, Authentication authentication) {
        guardadoService.quitarVacante(authentication.getName(), vacanteId);
        return ResponseEntity.noContent().build();
    }

    @Parameter(name = "proyectoId", description = "Identificador del proyecto", example = "1")
    @Operation(summary = "Guardar proyecto", description = "Solo postulantes o freelancers, y proyectos que buscan talento. Si ya estaba guardado no hace nada.")
    @PutMapping("/proyectos/{proyectoId}")
    public ResponseEntity<Void> guardarProyecto(@PathVariable Integer proyectoId, Authentication authentication) {
        guardadoService.guardarProyecto(authentication.getName(), proyectoId);
        return ResponseEntity.noContent().build();
    }

    @Parameter(name = "proyectoId", description = "Identificador del proyecto", example = "1")
    @Operation(summary = "Quitar proyecto guardado", description = "Si no estaba guardado no hace nada.")
    @DeleteMapping("/proyectos/{proyectoId}")
    public ResponseEntity<Void> quitarProyecto(@PathVariable Integer proyectoId, Authentication authentication) {
        guardadoService.quitarProyecto(authentication.getName(), proyectoId);
        return ResponseEntity.noContent().build();
    }
}
