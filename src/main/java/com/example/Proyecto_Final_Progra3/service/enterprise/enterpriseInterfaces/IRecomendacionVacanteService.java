package com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseInterfaces;

import com.example.Proyecto_Final_Progra3.dto.responsedto.VacanteRecomendadaResponseDTO;

import java.util.List;

/** RF36: recomendación de vacantes por coincidencia de habilidades. */
public interface IRecomendacionVacanteService {
    List<VacanteRecomendadaResponseDTO> recomendar(String username, int limite);
}
