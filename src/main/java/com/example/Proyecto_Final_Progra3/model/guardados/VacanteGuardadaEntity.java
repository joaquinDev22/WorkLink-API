package com.example.Proyecto_Final_Progra3.model.guardados;

import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.VacanteEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** RF37: vacante que un usuario guardó para revisar más tarde. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@IdClass(VacanteGuardadaId.class)
@Table(name = "vacante_guardada")
public class VacanteGuardadaEntity {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id")
    private PerfilEntity perfil;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vacante_id")
    private VacanteEntity vacante;

    @Column(name = "fecha_guardado", nullable = false, updatable = false)
    private LocalDateTime fechaGuardado = LocalDateTime.now();

    public VacanteGuardadaEntity(PerfilEntity perfil, VacanteEntity vacante) {
        this.perfil = perfil;
        this.vacante = vacante;
    }
}
