package com.example.Proyecto_Final_Progra3.service.notificacion;

import com.example.Proyecto_Final_Progra3.dto.responsedto.NotificacionResponseDTO;
import com.example.Proyecto_Final_Progra3.exceptions.domain.ResourceNotFoundException;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.NotificacionEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.TipoNotificacion;
import com.example.Proyecto_Final_Progra3.repository.PerfilRepository;
import com.example.Proyecto_Final_Progra3.repository.notificacion.NotificacionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificacionServiceImpl implements INotificacionService {

    static final int LIMITE_MAXIMO = 100;

    private final NotificacionRepository notificacionRepository;
    private final PerfilRepository perfilRepository;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Corre dentro de la transacción del caso de uso (la notificación se revierte si la operación se revierte),
     * pero un fallo al guardarla NUNCA revierte la operación: un aviso no puede impedir registrar un pago o una postulación.
     * Por eso se inserta con JDBC sobre la misma conexión (MySQL revierte solo la sentencia fallida) y no con JPA,
     * cuyas excepciones marcan toda la transacción como rollback-only. El error se registra en el log.
     */
    @Override
    @Transactional
    public void notificar(PerfilEntity destinatario, TipoNotificacion tipo, String titulo, String mensaje, String enlace) {
        if (destinatario == null || !destinatario.is_active() || tipo == null) {
            return;
        }
        try {
            jdbcTemplate.update(
                    "INSERT INTO notificacion (perfil_id, tipo, titulo, mensaje, enlace) VALUES (?, ?, ?, ?, ?)",
                    destinatario.getId(), tipo.name(), recortar(titulo, 120), recortar(mensaje, 300), recortar(enlace, 200));
        } catch (RuntimeException e) {
            log.error("No se pudo registrar la notificación {} para el perfil {}: {}", tipo, destinatario.getId(), e.getMessage());
        }
    }

    @Override
    public List<NotificacionResponseDTO> listarMias(String username, int limite) {
        int tamanio = Math.clamp(limite, 1, LIMITE_MAXIMO);
        return notificacionRepository
                .findByDestinatario_IdOrderByFechaCreacionDescIdDesc(perfil(username).getId(), PageRequest.of(0, tamanio))
                .stream().map(NotificacionServiceImpl::toDto).toList();
    }

    @Override
    public long contarNoLeidas(String username) {
        return notificacionRepository.countByDestinatario_IdAndLeidaFalse(perfil(username).getId());
    }

    @Override
    @Transactional
    public NotificacionResponseDTO marcarLeida(Integer notificacionId, String username) {
        // Se busca por id y destinatario: una notificación ajena responde 404, no revela que existe
        NotificacionEntity notificacion = notificacionRepository
                .findByIdAndDestinatario_Id(notificacionId, perfil(username).getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notificación no encontrada"));
        notificacion.setLeida(true);
        return toDto(notificacion);
    }

    @Override
    @Transactional
    public int marcarTodasLeidas(String username) {
        return notificacionRepository.marcarTodasLeidas(perfil(username).getId());
    }

    private PerfilEntity perfil(String username) {
        return perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
    }

    static String recortar(String texto, int max) {
        if (texto == null) return null;
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }

    private static NotificacionResponseDTO toDto(NotificacionEntity n) {
        return new NotificacionResponseDTO(n.getId(), n.getTipo(), n.getTitulo(), n.getMensaje(),
                n.getEnlace(), n.isLeida(), n.getFechaCreacion());
    }
}
