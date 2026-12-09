package com.example.Proyecto_Final_Progra3.service.guardados;

import com.example.Proyecto_Final_Progra3.dto.responsedto.GuardadosResponseDTO;
import com.example.Proyecto_Final_Progra3.exceptions.domain.BusinessRuleException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.ResourceNotFoundException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.UnauthorizedAccessException;
import com.example.Proyecto_Final_Progra3.mappers.ProyectoMapper;
import com.example.Proyecto_Final_Progra3.mappers.VacanteMapper;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.VacanteEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.enums.EstadoProyecto;
import com.example.Proyecto_Final_Progra3.model.freelance.proyecto.ProyectoEntity;
import com.example.Proyecto_Final_Progra3.model.guardados.ProyectoGuardadoEntity;
import com.example.Proyecto_Final_Progra3.model.guardados.ProyectoGuardadoId;
import com.example.Proyecto_Final_Progra3.model.guardados.VacanteGuardadaEntity;
import com.example.Proyecto_Final_Progra3.model.guardados.VacanteGuardadaId;
import com.example.Proyecto_Final_Progra3.repository.PerfilRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.VacanteRepository;
import com.example.Proyecto_Final_Progra3.repository.freelance.ProyectoRepository;
import com.example.Proyecto_Final_Progra3.repository.guardados.ProyectoGuardadoRepository;
import com.example.Proyecto_Final_Progra3.repository.guardados.VacanteGuardadaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GuardadoServiceImpl implements IGuardadoService {

    // Postulante y freelancer son la misma cuenta de candidato (el front alterna el modo): ambos pueden guardar
    private static final java.util.Set<String> ROLES_CANDIDATO = java.util.Set.of("POSTULANTE", "FREELANCER");
    private static final String SOLO_CANDIDATOS = "Solo los postulantes y freelancers pueden guardar vacantes o proyectos";

    private final PerfilRepository perfilRepository;
    private final VacanteRepository vacanteRepository;
    private final ProyectoRepository proyectoRepository;
    private final VacanteGuardadaRepository vacanteGuardadaRepository;
    private final ProyectoGuardadoRepository proyectoGuardadoRepository;
    private final VacanteMapper vacanteMapper;
    private final ProyectoMapper proyectoMapper;

    @Override
    @Transactional
    public void guardarVacante(String username, Integer vacanteId) {
        PerfilEntity perfil = candidato(username);
        if (vacanteGuardadaRepository.existsByPerfil_IdAndVacante_VacanteId(perfil.getId(), vacanteId)) return;
        VacanteEntity vacante = vacanteRepository.findById(vacanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante no encontrada"));
        if (!vacante.isActiva()) {
            throw new BusinessRuleException("La vacante ya no está disponible");
        }
        vacanteGuardadaRepository.save(new VacanteGuardadaEntity(perfil, vacante));
    }

    @Override
    @Transactional
    public void quitarVacante(String username, Integer vacanteId) {
        PerfilEntity perfil = candidato(username);
        vacanteGuardadaRepository.deleteById(new VacanteGuardadaId(perfil.getId(), vacanteId));
    }

    @Override
    @Transactional
    public void guardarProyecto(String username, Integer proyectoId) {
        PerfilEntity perfil = candidato(username);
        if (proyectoGuardadoRepository.existsByPerfil_IdAndProyecto_Id(perfil.getId(), proyectoId)) return;
        ProyectoEntity proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado"));
        if (proyecto.getEstado() != EstadoProyecto.BUSCANDO_TALENTO) {
            throw new BusinessRuleException("El proyecto ya no recibe propuestas");
        }
        proyectoGuardadoRepository.save(new ProyectoGuardadoEntity(perfil, proyecto));
    }

    @Override
    @Transactional
    public void quitarProyecto(String username, Integer proyectoId) {
        PerfilEntity perfil = candidato(username);
        proyectoGuardadoRepository.deleteById(new ProyectoGuardadoId(perfil.getId(), proyectoId));
    }

    @Override
    public GuardadosResponseDTO listarMios(String username) {
        PerfilEntity perfil = perfil(username);
        // Las vacantes dadas de baja no se muestran (RNF10); los proyectos se muestran con su estado actual
        List<VacanteEntity> vacantes = vacanteGuardadaRepository.findByPerfil_IdOrderByFechaGuardadoDesc(perfil.getId()).stream()
                .map(VacanteGuardadaEntity::getVacante).filter(VacanteEntity::isActiva).toList();
        List<ProyectoEntity> proyectos = proyectoGuardadoRepository.findByPerfil_IdOrderByFechaGuardadoDesc(perfil.getId()).stream()
                .map(ProyectoGuardadoEntity::getProyecto).toList();
        return new GuardadosResponseDTO(vacanteMapper.toDtoList(vacantes), proyectoMapper.toDtoList(proyectos));
    }

    @Override
    public Map<String, List<Integer>> idsMios(String username) {
        PerfilEntity perfil = perfil(username);
        return Map.of(
                "vacantes", vacanteGuardadaRepository.findByPerfil_IdOrderByFechaGuardadoDesc(perfil.getId()).stream()
                        .map(g -> g.getVacante().getVacanteId()).toList(),
                "proyectos", proyectoGuardadoRepository.findByPerfil_IdOrderByFechaGuardadoDesc(perfil.getId()).stream()
                        .map(g -> g.getProyecto().getId()).toList());
    }

    private PerfilEntity perfil(String username) {
        return perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
    }

    private PerfilEntity candidato(String username) {
        PerfilEntity perfil = perfil(username);
        if (perfil.getRol() == null || !ROLES_CANDIDATO.contains(perfil.getRol().getNombre())) {
            throw new UnauthorizedAccessException(SOLO_CANDIDATOS);
        }
        return perfil;
    }
}
