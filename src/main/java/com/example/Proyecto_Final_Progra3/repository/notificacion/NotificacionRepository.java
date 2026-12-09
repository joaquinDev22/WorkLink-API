package com.example.Proyecto_Final_Progra3.repository.notificacion;

import com.example.Proyecto_Final_Progra3.model.notificacion.NotificacionEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificacionRepository extends JpaRepository<NotificacionEntity, Integer> {

    List<NotificacionEntity> findByDestinatario_IdOrderByFechaCreacionDescIdDesc(Integer perfilId, Pageable pageable);

    long countByDestinatario_IdAndLeidaFalse(Integer perfilId);

    Optional<NotificacionEntity> findByIdAndDestinatario_Id(Integer id, Integer perfilId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update NotificacionEntity n set n.leida = true where n.destinatario.id = :perfilId and n.leida = false")
    int marcarTodasLeidas(@Param("perfilId") Integer perfilId);
}
