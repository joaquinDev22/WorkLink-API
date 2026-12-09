package com.example.Proyecto_Final_Progra3.service.guardados;

import com.example.Proyecto_Final_Progra3.dto.responsedto.GuardadosResponseDTO;

import java.util.List;
import java.util.Map;

/** RF37: vacantes y proyectos guardados por un candidato (postulante o freelancer). Guardar y quitar son idempotentes. */
public interface IGuardadoService {
    void guardarVacante(String username, Integer vacanteId);
    void quitarVacante(String username, Integer vacanteId);
    void guardarProyecto(String username, Integer proyectoId);
    void quitarProyecto(String username, Integer proyectoId);
    GuardadosResponseDTO listarMios(String username);
    Map<String, List<Integer>> idsMios(String username);
}
