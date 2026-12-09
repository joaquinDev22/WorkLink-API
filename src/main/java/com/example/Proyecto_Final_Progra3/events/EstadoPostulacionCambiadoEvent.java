package com.example.Proyecto_Final_Progra3.events;

import com.example.Proyecto_Final_Progra3.model.enterprise.EstadoPostulacion;

/** RF35: la empresa o el recruiter cambió el estado de una postulación. */
public record EstadoPostulacionCambiadoEvent(Integer postulacionId, EstadoPostulacion nuevoEstado) {}
