package com.example.Proyecto_Final_Progra3.repository.guardados;

import com.example.Proyecto_Final_Progra3.model.guardados.ProyectoGuardadoEntity;
import com.example.Proyecto_Final_Progra3.model.guardados.ProyectoGuardadoId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProyectoGuardadoRepository extends JpaRepository<ProyectoGuardadoEntity, ProyectoGuardadoId> {
    List<ProyectoGuardadoEntity> findByPerfil_IdOrderByFechaGuardadoDesc(Integer perfilId);
    boolean existsByPerfil_IdAndProyecto_Id(Integer perfilId, Integer proyectoId);
}
