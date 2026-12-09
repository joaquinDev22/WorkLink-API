package com.example.Proyecto_Final_Progra3.dto.responsedto;

import java.util.List;

/** RF37: vacantes y proyectos guardados por el usuario autenticado. */
public record GuardadosResponseDTO(List<VacanteResponseDTO> vacantes, List<ProyectoResponseDTO> proyectos) {}
