package com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseImpl;

import com.example.Proyecto_Final_Progra3.dto.responsedto.PostulacionResponseDTO;
import com.example.Proyecto_Final_Progra3.exceptions.domain.BadRequestException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.BusinessRuleException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.ResourceNotFoundException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.UnauthorizedAccessException;
import com.example.Proyecto_Final_Progra3.mappers.PostulacionVacanteMapper;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.employee.EmployeeEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.EmpresaEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.EntrevistaEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.EstadoPostulacion;
import com.example.Proyecto_Final_Progra3.model.enterprise.PostulacionVacanteEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.RecruiterEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.VacanteEntity;
import com.example.Proyecto_Final_Progra3.repository.EmployeeRepository;
import com.example.Proyecto_Final_Progra3.repository.PerfilRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.EmpresaRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.EntrevistaRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.PostulacionVacanteRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.RecruiterRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.VacanteRepository;
import com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseInterfaces.IPostulacionVacanteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.Proyecto_Final_Progra3.util.CsvWriter;
import com.example.Proyecto_Final_Progra3.util.MatchHabilidades;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostulacionVacanteServiceImpl implements IPostulacionVacanteService {

    private final PostulacionVacanteRepository postulacionRepository;
    private final VacanteRepository vacanteRepository;
    private final EmployeeRepository employeeRepository;
    private final PerfilRepository perfilRepository;
    private final EmpresaRepository empresaRepository;
    private final RecruiterRepository recruiterRepository;
    private final com.example.Proyecto_Final_Progra3.repository.enterprise.PortfolioRepository portfolioRepository;
    private final EntrevistaRepository entrevistaRepository;
    private final PostulacionVacanteMapper postulacionVacanteMapper;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final com.example.Proyecto_Final_Progra3.repository.employee.EmployeeHabilidadRepository employeeHabilidadRepository;

    @Override
    @Transactional
    public PostulacionResponseDTO postularseMe(String username, Integer vacanteId, String mensaje, MultipartFile cv) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
                
        EmployeeEntity employee = employeeRepository.findByPerfil(perfil)
                .orElseThrow(() -> new UnauthorizedAccessException("Solo los empleados pueden postularse a vacantes"));
                
        return postularse(vacanteId, employee.getEmployeeId(), mensaje, cv);
    }

    // Solo se usa desde la versión /me: el endpoint que recibía el id del dueño se eliminó (suplantación)
    private PostulacionResponseDTO postularse(Integer vacanteId, Integer employeeId, String mensaje, MultipartFile cv) {
        VacanteEntity vacante = vacanteRepository.findById(vacanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante no encontrada"));
        if (!vacante.isActiva()) {
            throw new BusinessRuleException("Esta vacante ya no recibe postulaciones");
        }

        EmployeeEntity employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Empleado no encontrado"));

        if (postulacionRepository.existsByVacante_VacanteIdAndEmployee_EmployeeId(vacanteId, employeeId)) {
            throw new BusinessRuleException("Ya te postulaste a esta vacante");
        }

        PostulacionVacanteEntity postulacion = new PostulacionVacanteEntity();
        postulacion.setVacante(vacante);
        postulacion.setEmployee(employee);
        postulacion.setFechaPostulacion(LocalDate.now());
        postulacion.setEstado(EstadoPostulacion.PENDIENTE);
        postulacion.setMensaje(mensaje);

        if (cv != null && !cv.isEmpty()) {
            if (!"application/pdf".equals(cv.getContentType())) {
                throw new BadRequestException("El CV debe ser un archivo PDF.");
            }
            if (cv.getSize() > 5L * 1024 * 1024) {   // RF06: CV hasta 5 MB (el límite global de subida es 8 MB por el banner)
                throw new BadRequestException("El CV no puede superar los 5 MB.");
            }
            try {
                postulacion.setCv(cv.getBytes());
            } catch (IOException e) {
                throw new BusinessRuleException("Error al procesar el archivo PDF del CV.");
            }
        } else {
            // Sin archivo adjunto se usa el CV guardado en el perfil (la columna cv es NOT NULL)
            byte[] cvPerfil = portfolioRepository.findByEmployee_EmployeeId(employeeId)
                    .map(p -> p.getCv()).filter(b -> b != null && b.length > 0)
                    .orElseThrow(() -> new BadRequestException("Adjuntá un CV en PDF o subilo primero a tu perfil."));
            postulacion.setCv(cvPerfil);
        }

        PostulacionVacanteEntity guardada = postulacionRepository.save(postulacion);
        eventPublisher.publishEvent(new com.example.Proyecto_Final_Progra3.events.PostulacionVacanteRegistradaEvent(guardada.getPostulacionVacanteId()));   // RF35
        return postulacionVacanteMapper.toDto(guardada);
    }

    @Override
    public List<PostulacionResponseDTO> listarPostulantes(Integer vacanteId, String username) {
        VacanteEntity vacante = vacanteRepository.findById(vacanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante no encontrada"));
        validarGestionVacante(vacante, username);
        return postulacionVacanteMapper.toDtoList(postulacionRepository.findByVacante_VacanteId(vacanteId));
    }

    @Override
    public List<PostulacionResponseDTO> listarTodas(String username) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));

        // 1. Si es Empresa directa
        EmpresaEntity empresa = empresaRepository.findByPerfil(perfil).orElse(null);
        if (empresa != null) {
            return postulacionVacanteMapper.toDtoList(postulacionRepository.findByVacante_Empresa_Id(empresa.getId()));
        }

        // 2. Si es Recruiter asociado a una Empresa
        RecruiterEntity recruiter = recruiterRepository.findByPerfil(perfil).orElse(null);
        if (recruiter != null && recruiter.getEmpresa() != null) {
            return postulacionVacanteMapper.toDtoList(postulacionRepository.findByVacante_Empresa_Id(recruiter.getEmpresa().getId()));
        }

        // 3. Si es Empleado / Postulante personal
        EmployeeEntity employee = employeeRepository.findByPerfil(perfil).orElse(null);
        if (employee != null) {
            return postulacionVacanteMapper.toDtoList(postulacionRepository.findByEmployee_EmployeeId(employee.getEmployeeId()));
        }

        return List.of();
    }

    @Override
    @Transactional
    public PostulacionResponseDTO cambiarEstado(Integer vacanteId, Integer postulacionId, EstadoPostulacion nuevoEstado, String username) {
        PostulacionVacanteEntity postulacion = postulacionRepository.findById(postulacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada"));

        if (!postulacion.getVacante().getVacanteId().equals(vacanteId)) {
            throw new BusinessRuleException("La postulación no pertenece a la vacante indicada");
        }

        validarGestionVacante(postulacion.getVacante(), username);

        EstadoPostulacion actual = postulacion.getEstado();
        if (nuevoEstado == actual) {
            return postulacionVacanteMapper.toDto(postulacion);
        }

        // Con una entrevista programada el estado queda fijo: primero hay que cancelarla o esperar a que ocurra
        boolean tieneEntrevistaProgramada = entrevistaRepository
                .findByPostulacion_PostulacionVacanteId(postulacionId).stream()
                .anyMatch(EntrevistaEntity::estaProgramada);
        if (tieneEntrevistaProgramada) {
            throw new BusinessRuleException("No se puede cambiar el estado: el postulante tiene una entrevista agendada. Cancelala o esperá a que se realice.");
        }

        // El proceso solo avanza: no se puede volver a una etapa anterior
        if (actual != null && actual.esFinal()) {
            throw new BusinessRuleException("La postulación ya fue rechazada y no admite cambios de estado");
        }
        if (actual != null && !actual.puedeAvanzarA(nuevoEstado)) {
            throw new BusinessRuleException("El estado de la postulación no puede retroceder de " + actual + " a " + nuevoEstado);
        }

        postulacion.setEstado(nuevoEstado);
        PostulacionVacanteEntity guardada = postulacionRepository.save(postulacion);
        eventPublisher.publishEvent(new com.example.Proyecto_Final_Progra3.events.EstadoPostulacionCambiadoEvent(postulacionId, nuevoEstado));   // RF35
        return postulacionVacanteMapper.toDto(guardada);
    }

    @Override
    public byte[] exportarPostulantesCsv(Integer vacanteId, String username) {
        VacanteEntity vacante = vacanteRepository.findById(vacanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante no encontrada"));
        validarGestionVacante(vacante, username);

        CsvWriter csv = new CsvWriter().fila(List.of("Candidato", "Email", "Fecha de postulación", "Estado",
                "Coincidencia de habilidades (%)", "Habilidades coincidentes", "Habilidades faltantes", "Mensaje"));
        List<PostulacionVacanteEntity> postulaciones = postulacionRepository.findByVacante_VacanteId(vacanteId).stream()
                .sorted(Comparator.comparing(PostulacionVacanteEntity::getFechaPostulacion).reversed())
                .toList();
        for (PostulacionVacanteEntity p : postulaciones) {
            EmployeeEntity e = p.getEmployee();
            List<String> habilidades = employeeHabilidadRepository.findByEmployee(e).stream()
                    .map(eh -> eh.getHabilidad().getNombreHabilidad()).toList();
            MatchHabilidades.Resultado match = MatchHabilidades.calcular(habilidades, vacante.getEtiquetas());
            csv.fila(Arrays.asList(
                    e.getNombre() + " " + e.getApellido(),
                    e.getEmail(),
                    p.getFechaPostulacion() == null ? "" : p.getFechaPostulacion().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    p.getEstado(),
                    match.porcentaje(),
                    String.join(", ", match.coincidentes()),
                    String.join(", ", match.faltantes()),
                    p.getMensaje()));
        }
        return csv.toBytes();
    }

    // RF19: solo la empresa dueña de la vacante o un recruiter de esa misma empresa gestionan sus postulaciones
    private void validarGestionVacante(VacanteEntity vacante, String username) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
        boolean esEmpresa = vacante.getEmpresa() != null && vacante.getEmpresa().getPerfil() != null
                && vacante.getEmpresa().getPerfil().getUsuario().equals(username);
        boolean esRecruiter = vacante.getEmpresa() != null && recruiterRepository.findByPerfil(perfil)
                .map(r -> r.getEmpresa() != null && r.getEmpresa().getId().equals(vacante.getEmpresa().getId()))
                .orElse(false);
        if (!esEmpresa && !esRecruiter) {
            throw new UnauthorizedAccessException("Solo la empresa dueña de la vacante o sus recruiters pueden gestionar sus postulaciones");
        }
    }
}
