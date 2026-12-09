package com.example.Proyecto_Final_Progra3.repository.guardados;

import com.example.Proyecto_Final_Progra3.model.guardados.VacanteGuardadaEntity;
import com.example.Proyecto_Final_Progra3.model.guardados.VacanteGuardadaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VacanteGuardadaRepository extends JpaRepository<VacanteGuardadaEntity, VacanteGuardadaId> {
    List<VacanteGuardadaEntity> findByPerfil_IdOrderByFechaGuardadoDesc(Integer perfilId);
    boolean existsByPerfil_IdAndVacante_VacanteId(Integer perfilId, Integer vacanteId);
}
