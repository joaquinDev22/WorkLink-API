package com.example.Proyecto_Final_Progra3.service.notificacion;

import com.example.Proyecto_Final_Progra3.dto.responsedto.NotificacionResponseDTO;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.TipoNotificacion;

import java.util.List;

/** RF35: centro de notificaciones in-app. */
public interface INotificacionService {

    /** Registra una notificación para el perfil indicado. Ignora destinatarios nulos o inactivos. */
    void notificar(PerfilEntity destinatario, TipoNotificacion tipo, String titulo, String mensaje, String enlace);

    List<NotificacionResponseDTO> listarMias(String username, int limite);

    long contarNoLeidas(String username);

    NotificacionResponseDTO marcarLeida(Integer notificacionId, String username);

    int marcarTodasLeidas(String username);
}
