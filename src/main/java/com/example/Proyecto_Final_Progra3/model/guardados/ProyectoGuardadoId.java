package com.example.Proyecto_Final_Progra3.model.guardados;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Clave compuesta (perfil, proyecto) de {@link ProyectoGuardadoEntity}. */
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ProyectoGuardadoId implements Serializable {
    private Integer perfil;
    private Integer proyecto;
}
