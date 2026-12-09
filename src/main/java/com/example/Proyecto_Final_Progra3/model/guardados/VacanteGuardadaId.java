package com.example.Proyecto_Final_Progra3.model.guardados;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Clave compuesta (perfil, vacante) de {@link VacanteGuardadaEntity}. */
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class VacanteGuardadaId implements Serializable {
    private Integer perfil;
    private Integer vacante;
}
