package com.example.Proyecto_Final_Progra3.service.notificacion;

import com.example.Proyecto_Final_Progra3.dto.responsedto.NotificacionResponseDTO;
import com.example.Proyecto_Final_Progra3.exceptions.domain.ResourceNotFoundException;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.NotificacionEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.TipoNotificacion;
import com.example.Proyecto_Final_Progra3.repository.PerfilRepository;
import com.example.Proyecto_Final_Progra3.repository.notificacion.NotificacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificacionServiceImpl implements INotificacionService {

    static final int LIMITE_MAXIMO = 100;

    private final NotificacionRepository notificacionRepository;
    private final PerfilRepository perfilRepository;

    @Override
    @Transactional
    public void notificar(PerfilEntity destinatario, TipoNotificacion tipo, String titulo, String mensaje, String enlace) {
        if (destinatario == null || !destinatario.is_active()) {
            return;
        }
        notificacionRepository.save(NotificacionEntity.builder()
                .destinatario(destinatario)
                .tipo(tipo)
                .titulo(recortar(titulo, 120))
                .mensaje(recortar(mensaje, 300))
                .enlace(recortar(enlace, 200))
                .build());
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
