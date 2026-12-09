package com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseImpl;

import com.example.Proyecto_Final_Progra3.dto.responsedto.VacanteRecomendadaResponseDTO;
import com.example.Proyecto_Final_Progra3.exceptions.domain.ResourceNotFoundException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.UnauthorizedAccessException;
import com.example.Proyecto_Final_Progra3.mappers.VacanteMapper;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.employee.EmployeeEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.VacanteEntity;
import com.example.Proyecto_Final_Progra3.repository.EmployeeRepository;
import com.example.Proyecto_Final_Progra3.repository.PerfilRepository;
import com.example.Proyecto_Final_Progra3.repository.employee.EmployeeHabilidadRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.PostulacionVacanteRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.VacanteRepository;
import com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseInterfaces.IRecomendacionVacanteService;
import com.example.Proyecto_Final_Progra3.util.MatchHabilidades;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecomendacionVacanteServiceImpl implements IRecomendacionVacanteService {

    static final int LIMITE_MAXIMO = 50;

    private final PerfilRepository perfilRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeHabilidadRepository employeeHabilidadRepository;
    private final VacanteRepository vacanteRepository;
    private final PostulacionVacanteRepository postulacionRepository;
    private final VacanteMapper vacanteMapper;

    @Override
    public List<VacanteRecomendadaResponseDTO> recomendar(String username, int limite) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
        EmployeeEntity employee = employeeRepository.findByPerfil(perfil)
                .orElseThrow(() -> new UnauthorizedAccessException("Las recomendaciones son para postulantes"));

        List<String> habilidades = employeeHabilidadRepository.findByEmployee(employee).stream()
                .map(eh -> eh.getHabilidad().getNombreHabilidad()).toList();
        if (habilidades.isEmpty()) {
            return List.of();   // el front invita a cargar habilidades en el perfil
        }

        Set<Integer> yaPostulado = postulacionRepository.findByEmployee_EmployeeId(employee.getEmployeeId()).stream()
                .map(p -> p.getVacante().getVacanteId()).collect(Collectors.toSet());
        LocalDate hoy = LocalDate.now();

        return vacanteRepository.findByActivaTrue().stream()
                .filter(v -> v.getFinalizacion() == null || !v.getFinalizacion().isBefore(hoy))
                .filter(v -> !yaPostulado.contains(v.getVacanteId()))
                .map(v -> recomendacion(v, habilidades))
                .filter(r -> r.porcentajeMatch() > 0)
                .sorted(Comparator.comparingInt(VacanteRecomendadaResponseDTO::porcentajeMatch).reversed()
                        .thenComparing(r -> r.habilidadesCoincidentes().size(), Comparator.reverseOrder())
                        .thenComparing(r -> r.vacante().publicacion(), Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(Math.clamp(limite, 1, LIMITE_MAXIMO))
                .toList();
    }

    private VacanteRecomendadaResponseDTO recomendacion(VacanteEntity vacante, List<String> habilidades) {
        MatchHabilidades.Resultado match = MatchHabilidades.calcular(habilidades, vacante.getEtiquetas());
        return new VacanteRecomendadaResponseDTO(vacanteMapper.toDto(vacante), match.porcentaje(),
                match.coincidentes(), match.faltantes());
    }
}
