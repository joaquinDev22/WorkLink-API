package com.example.Proyecto_Final_Progra3.dto.responsedto;

import com.example.Proyecto_Final_Progra3.model.notificacion.TipoNotificacion;

import java.time.LocalDateTime;

public record NotificacionResponseDTO(
        Integer id,
        TipoNotificacion tipo,
        String titulo,
        String mensaje,
        String enlace,
        boolean leida,
        LocalDateTime fechaCreacion
) {}
