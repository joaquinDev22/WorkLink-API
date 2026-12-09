package com.example.Proyecto_Final_Progra3.model.guardados;

import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.proyecto.ProyectoEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** RF37: proyecto que un usuario guardó para revisar más tarde. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@IdClass(ProyectoGuardadoId.class)
@Table(name = "proyecto_guardado")
public class ProyectoGuardadoEntity {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id")
    private PerfilEntity perfil;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proyecto_id")
    private ProyectoEntity proyecto;

    @Column(name = "fecha_guardado", nullable = false, updatable = false)
    private LocalDateTime fechaGuardado = LocalDateTime.now();

    public ProyectoGuardadoEntity(PerfilEntity perfil, ProyectoEntity proyecto) {
        this.perfil = perfil;
        this.proyecto = proyecto;
    }
}
