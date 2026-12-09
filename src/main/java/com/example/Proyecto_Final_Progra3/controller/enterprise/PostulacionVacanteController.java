package com.example.Proyecto_Final_Progra3.controller.enterprise;

import com.example.Proyecto_Final_Progra3.dto.responsedto.PostulacionResponseDTO;
import com.example.Proyecto_Final_Progra3.model.enterprise.EstadoPostulacion;
import com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseInterfaces.IPostulacionVacanteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/vacantes/{vacanteId}/postulaciones")
@RequiredArgsConstructor
@Tag(name = "Empleo", description = "Gestión de empresas, vacantes laborales, postulantes, entrevistas, habilidades y portfolios profesionales.")
public class PostulacionVacanteController {

    private final IPostulacionVacanteService postulacionService;

    @Parameter(name = "vacanteId", description = "Identificador de la vacante", example = "1")
    @Parameter(name = "mensaje", description = "Mensaje de presentación enviado junto con la postulación", example = "Estoy interesado en la vacante y considero que mi perfil se ajusta a los requisitos.")
    @Operation(summary = "Postularme a una vacante", description = "Permite al usuario autenticado postularse a una vacante adjuntando un mensaje y opcionalmente un currículum vitae.")
    @PostMapping("/me")
    public ResponseEntity<PostulacionResponseDTO> postularseMe(
            @PathVariable Integer vacanteId,
            Authentication authentication,
            @RequestParam("mensaje") String mensaje,
            @RequestParam(value = "cv", required = false) MultipartFile cv) {
        return ResponseEntity.ok(postulacionService.postularseMe(authentication.getName(), vacanteId, mensaje, cv));
    }

    @Parameter(name = "vacanteId", description = "Identificador de la vacante", example = "1")
    @Operation(summary = "Ver postulantes de una vacante", description = "Obtiene la lista de postulantes registrados para una vacante específica.")
    @GetMapping
    public ResponseEntity<List<PostulacionResponseDTO>> verPostulantes(@PathVariable Integer vacanteId, Authentication authentication) {
        return ResponseEntity.ok(postulacionService.listarPostulantes(vacanteId, authentication.getName()));
    }

    @Parameter(name = "vacanteId", description = "Identificador de la vacante", example = "1")
    @Operation(summary = "Exportar postulantes a CSV (RF38)", description = "Descarga los postulantes de la vacante en un CSV para Excel (UTF-8, separador ';') con estado y porcentaje de coincidencia de habilidades. Solo la empresa dueña o sus recruiters.")
    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportarCsv(@PathVariable Integer vacanteId, Authentication authentication) {
        byte[] csv = postulacionService.exportarPostulantesCsv(vacanteId, authentication.getName());
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("postulantes-vacante-" + vacanteId + ".csv").build().toString())
                .body(csv);
    }

    @Parameter(name = "vacanteId", description = "Identificador de la vacante", example = "1")
    @Parameter(name = "postulacionId", description = "Identificador de la postulación", example = "1")
    @Parameter(name = "nuevoEstado", description = "Nuevo estado de la postulación (PENDIENTE, VISUALIZADO, ENTREVISTA_AGENDADA, RECHAZADO)", example = "VISUALIZADO")
    @Operation(summary = "Cambiar estado de postulación", description = "Permite a la empresa o recruiter modificar el estado del candidato en el proceso de selección.")
    @PutMapping("/{postulacionId}/estado")
    public ResponseEntity<PostulacionResponseDTO> cambiarEstado(
            @PathVariable Integer vacanteId,
            @PathVariable Integer postulacionId,
            @RequestParam EstadoPostulacion nuevoEstado,
            Authentication authentication) {
        return ResponseEntity.ok(postulacionService.cambiarEstado(vacanteId, postulacionId, nuevoEstado, authentication.getName()));
    }
}
