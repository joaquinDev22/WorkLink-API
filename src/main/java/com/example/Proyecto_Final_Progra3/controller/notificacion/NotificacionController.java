package com.example.Proyecto_Final_Progra3.controller.notificacion;

import com.example.Proyecto_Final_Progra3.dto.responsedto.NotificacionResponseDTO;
import com.example.Proyecto_Final_Progra3.service.notificacion.INotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
@Tag(name = "Notificaciones", description = "RF35: centro de notificaciones in-app del usuario autenticado.")
public class NotificacionController {

    private final INotificacionService notificacionService;

    @Operation(summary = "Mis notificaciones", description = "Devuelve las notificaciones del usuario autenticado, de la más nueva a la más vieja (máximo 100).")
    @GetMapping("/me")
    public ResponseEntity<List<NotificacionResponseDTO>> listarMias(Authentication authentication,
                                                                    @RequestParam(defaultValue = "30") int limite) {
        return ResponseEntity.ok(notificacionService.listarMias(authentication.getName(), limite));
    }

    @Operation(summary = "Cantidad de no leídas", description = "Cantidad de notificaciones sin leer, para el indicador de la campana.")
    @GetMapping("/me/no-leidas")
    public ResponseEntity<Map<String, Long>> contarNoLeidas(Authentication authentication) {
        return ResponseEntity.ok(Map.of("noLeidas", notificacionService.contarNoLeidas(authentication.getName())));
    }

    @Operation(summary = "Marcar como leída", description = "Marca una notificación propia como leída.")
    @PatchMapping("/{id}/leida")
    public ResponseEntity<NotificacionResponseDTO> marcarLeida(@PathVariable Integer id, Authentication authentication) {
        return ResponseEntity.ok(notificacionService.marcarLeida(id, authentication.getName()));
    }

    @Operation(summary = "Marcar todas como leídas", description = "Marca como leídas todas las notificaciones del usuario autenticado.")
    @PatchMapping("/me/leidas")
    public ResponseEntity<Map<String, Integer>> marcarTodasLeidas(Authentication authentication) {
        return ResponseEntity.ok(Map.of("actualizadas", notificacionService.marcarTodasLeidas(authentication.getName())));
    }
}
