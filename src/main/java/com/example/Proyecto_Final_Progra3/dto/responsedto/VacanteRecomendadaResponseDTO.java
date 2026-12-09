package com.example.Proyecto_Final_Progra3.dto.responsedto;

import java.util.List;

/** RF36: vacante sugerida al postulante con su porcentaje de coincidencia de habilidades. */
public record VacanteRecomendadaResponseDTO(
        VacanteResponseDTO vacante,
        int porcentajeMatch,
        List<String> habilidadesCoincidentes,
        List<String> habilidadesFaltantes
) {}
