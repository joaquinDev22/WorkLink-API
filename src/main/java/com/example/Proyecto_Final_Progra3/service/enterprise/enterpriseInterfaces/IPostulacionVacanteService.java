package com.example.Proyecto_Final_Progra3.service.enterprise.enterpriseInterfaces;

import com.example.Proyecto_Final_Progra3.dto.responsedto.PostulacionResponseDTO;
import com.example.Proyecto_Final_Progra3.model.enterprise.EstadoPostulacion;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface IPostulacionVacanteService {
    PostulacionResponseDTO postularseMe(String username, Integer vacanteId, String mensaje, MultipartFile cv);
    List<PostulacionResponseDTO> listarPostulantes(Integer vacanteId, String username);
    List<PostulacionResponseDTO> listarTodas(String username);
    PostulacionResponseDTO cambiarEstado(Integer vacanteId, Integer postulacionId, EstadoPostulacion nuevoEstado, String username);

    /** RF38: postulantes de la vacante en CSV (UTF-8 con BOM, separador ';'). */
    byte[] exportarPostulantesCsv(Integer vacanteId, String username);
}
