package com.example.Proyecto_Final_Progra3.service.freelance.freelanceImpl;

import com.example.Proyecto_Final_Progra3.dto.requestdto.ProyectoRequestDTO;
import com.example.Proyecto_Final_Progra3.dto.responsedto.ProyectoResponseDTO;
import com.example.Proyecto_Final_Progra3.exceptions.domain.BusinessRuleException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.ResourceNotFoundException;
import com.example.Proyecto_Final_Progra3.exceptions.domain.UnauthorizedAccessException;
import com.example.Proyecto_Final_Progra3.mappers.ProyectoMapper;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.employee.EmployeeEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.ClientEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.enums.EstadoPostulacionProyecto;
import com.example.Proyecto_Final_Progra3.model.freelance.enums.EstadoProyecto;
import com.example.Proyecto_Final_Progra3.model.freelance.proyecto.PostulacionProyectoEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.proyecto.ProyectoEntity;
import com.example.Proyecto_Final_Progra3.repository.EmployeeRepository;
import com.example.Proyecto_Final_Progra3.repository.PerfilRepository;
import com.example.Proyecto_Final_Progra3.repository.freelance.ClientRepository;
import com.example.Proyecto_Final_Progra3.repository.freelance.PostulacionProyectoRepository;
import com.example.Proyecto_Final_Progra3.repository.freelance.ProyectoRepository;
import com.example.Proyecto_Final_Progra3.service.freelance.freelanceInterfaces.IProyectoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProyectoServiceImpl implements IProyectoService {

    private final ProyectoRepository proyectoRepository;
    private final ClientRepository clientRepository;
    private final PerfilRepository perfilRepository;
    private final EmployeeRepository employeeRepository;
    private final ProyectoMapper proyectoMapper;
    private final PostulacionProyectoRepository postulacionProyectoRepository;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

    // Solo se usa desde la versión /me: el endpoint que recibía el id del dueño se eliminó (suplantación)
    private ProyectoResponseDTO crearProyecto(ProyectoRequestDTO dto) {
        ClientEntity client = clientRepository.findById(dto.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));

        ProyectoEntity proyecto = new ProyectoEntity();
        proyecto.setNombreProyecto(dto.nombreProyecto());
        proyecto.setArea(dto.area());
        proyecto.setDescripcion(dto.descripcion());
        proyecto.setFechaPublicacion(LocalDate.now());
        proyecto.setPresupuestoMax(dto.presupuestoMax());
        proyecto.setPresupuestoMin(dto.presupuestoMin());
        proyecto.setClient(client);

        proyecto.setDuracion(dto.duracion());
        proyecto.setTipoPago(dto.tipoPago());
        proyecto.setHabilidades(dto.habilidades());

        ProyectoEntity guardado = proyectoRepository.save(proyecto);
        return proyectoMapper.toDto(guardado);
    }

    @Override
    @Transactional
    public ProyectoResponseDTO crearMiProyecto(String username, ProyectoRequestDTO dto) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));

        ClientEntity client = clientRepository.findByPerfil(perfil)
                .orElseThrow(() -> new UnauthorizedAccessException("Solo los clientes pueden crear proyectos"));

        ProyectoRequestDTO dtoConCliente = new ProyectoRequestDTO(
                dto.nombreProyecto(),
                dto.area(),
                dto.descripcion(),
                dto.presupuestoMax(),
                dto.presupuestoMin(),
                client.getClienteId(),
                dto.duracion(),
                dto.tipoPago(),
                dto.habilidades()
        );
        return crearProyecto(dtoConCliente);
    }

    @Override
    @Transactional
    public void cancelarMiProyecto(Integer id, String username) {
        ProyectoEntity proyecto = proyectoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado"));

        if (proyecto.getClient() == null || proyecto.getClient().getPerfil() == null || !proyecto.getClient().getPerfil().getUsuario().equals(username)) {
            throw new UnauthorizedAccessException("No tienes permiso para cancelar este proyecto");
        }

        if (proyecto.getEstado() != EstadoProyecto.BUSCANDO_TALENTO) {
            throw new BusinessRuleException("Solo puedes cancelar proyectos que estén buscando talento");
        }

        proyecto.setEstado(EstadoProyecto.CANCELADO);
        proyectoRepository.save(proyecto);
    }

    @Override
    @Transactional
    public void eliminarMiProyecto(Integer id, String username) {
        ProyectoEntity proyecto = proyectoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado"));

        if (proyecto.getClient() == null || proyecto.getClient().getPerfil() == null || !proyecto.getClient().getPerfil().getUsuario().equals(username)) {
            throw new UnauthorizedAccessException("No tienes permiso para eliminar este proyecto");
        }

        // Solo sin freelancer: un proyecto adjudicado ya tiene hitos y pagos que no se pueden perder
        if (proyecto.getEstado() != EstadoProyecto.BUSCANDO_TALENTO && proyecto.getEstado() != EstadoProyecto.CANCELADO) {
            throw new BusinessRuleException("Solo puedes eliminar proyectos que todavía no tengan un freelancer asignado");
        }

        postulacionProyectoRepository.deleteAll(postulacionProyectoRepository.findByProyecto_Id(id));
        proyectoRepository.delete(proyecto);
    }

    @Override
    @Transactional
    public ProyectoResponseDTO actualizarMiProyecto(Integer id, String username, ProyectoRequestDTO dto) {
        ProyectoEntity proyecto = proyectoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado"));

        if (proyecto.getClient() == null || proyecto.getClient().getPerfil() == null || !proyecto.getClient().getPerfil().getUsuario().equals(username)) {
            throw new UnauthorizedAccessException("No tienes permiso para modificar este proyecto");
        }

        if (proyecto.getEstado() != EstadoProyecto.BUSCANDO_TALENTO) {
            throw new BusinessRuleException("Solo se pueden modificar proyectos que se encuentren en estado BUSCANDO_TALENTO");
        }

        proyecto.setNombreProyecto(dto.nombreProyecto());
        proyecto.setArea(dto.area());
        proyecto.setDescripcion(dto.descripcion());
        proyecto.setPresupuestoMin(dto.presupuestoMin());
        proyecto.setPresupuestoMax(dto.presupuestoMax());
        proyecto.setDuracion(dto.duracion());
        proyecto.setTipoPago(dto.tipoPago());
        proyecto.setHabilidades(dto.habilidades());

        ProyectoEntity guardado = proyectoRepository.save(proyecto);
        return proyectoMapper.toDto(guardado);
    }

    @Override
    public ProyectoResponseDTO buscarPorId(Integer id) {
        return proyectoRepository.findById(id)
                .map(proyectoMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado"));
    }

    @Override
    public ProyectoResponseDTO buscarPorUuid(UUID uuid) {
        return proyectoRepository.findByUuid(uuid)
                .map(proyectoMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con UUID: " + uuid));
    }

    @Override
    public List<ProyectoResponseDTO> listarTodos() {
        return proyectoMapper.toDtoList(proyectoRepository.findAll());
    }

    @Override
    public List<ProyectoResponseDTO> listarMisProyectosPublicados(String username) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));

        ClientEntity client = clientRepository.findByPerfil(perfil).orElse(null);
        if (client == null) {
            return Collections.emptyList();
        }

        return proyectoMapper.toDtoList(proyectoRepository.findByClient_ClienteId(client.getClienteId()));
    }

    @Override
    public List<ProyectoResponseDTO> listarMisProyectosAsignados(String username) {
        PerfilEntity perfil = perfilRepository.findByUsuario(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));

        EmployeeEntity employee = employeeRepository.findByPerfil(perfil).orElse(null);
        if (employee == null) {
            return Collections.emptyList();
        }

        return proyectoMapper.toDtoList(proyectoRepository.findByFreelancer_EmployeeId(employee.getEmployeeId()));
    }

    @Override
    @Transactional
    public ProyectoResponseDTO asignarFreelancer(Integer proyectoId, Integer employeeId, String username) {
        ProyectoEntity proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado"));

        if (proyecto.getClient() == null || proyecto.getClient().getPerfil() == null || !proyecto.getClient().getPerfil().getUsuario().equals(username)) {
            throw new UnauthorizedAccessException("No tienes permiso para adjudicar este proyecto");
        }

        if (proyecto.getEstado() != EstadoProyecto.BUSCANDO_TALENTO) {
            throw new BusinessRuleException("Solo se pueden asignar propuestas a proyectos en estado BUSCANDO_TALENTO");
        }

        // RF27: solo se adjudica a quien se postuló; su costo propuesto pasa a ser el monto acordado (D3)
        PostulacionProyectoEntity propuesta = postulacionProyectoRepository
                .findByProyecto_IdAndEmployee_EmployeeId(proyectoId, employeeId)
                .orElseThrow(() -> new BusinessRuleException("El freelancer " + employeeId + " no envió una propuesta a este proyecto"));
        propuesta.setEstado(EstadoPostulacionProyecto.ACEPTADA);
        postulacionProyectoRepository.save(propuesta);

        proyecto.setFreelancer(propuesta.getEmployee());
        proyecto.setEstado(EstadoProyecto.EN_PROGRESO);

        ProyectoEntity guardado = proyectoRepository.save(proyecto);
        eventPublisher.publishEvent(new com.example.Proyecto_Final_Progra3.events.PropuestaProyectoEvent(
                propuesta.getId(), com.example.Proyecto_Final_Progra3.events.PropuestaProyectoEvent.Tipo.ACEPTADA));   // RF35
        return proyectoMapper.toDto(guardado);
    }
}
