-- Migración para una base existente (ddl-auto: none). Correr una sola vez.
-- TFI: tablas de los requisitos adicionales RF35 (notificaciones) y RF37 (guardados).
-- RF36 (recomendaciones) y RF38 (exportación CSV) no requieren tablas nuevas.
use bd_proyecto_final;

-- RF35: notificaciones persistentes in-app (una fila por destinatario)
CREATE TABLE notificacion (
    notificacion_id INT AUTO_INCREMENT PRIMARY KEY,
    perfil_id INT NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    titulo VARCHAR(120) NOT NULL,
    mensaje VARCHAR(300) NOT NULL,
    enlace VARCHAR(200) NULL,
    leida BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (perfil_id) REFERENCES perfil(perfil_id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_notificacion_perfil_leida (perfil_id, leida, fecha_creacion)
) ENGINE=InnoDB;

-- RF37: vacantes guardadas por un postulante
CREATE TABLE vacante_guardada (
    perfil_id INT NOT NULL,
    vacante_id INT NOT NULL,
    fecha_guardado DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (perfil_id, vacante_id),
    FOREIGN KEY (perfil_id) REFERENCES perfil(perfil_id) ON DELETE CASCADE ON UPDATE CASCADE,
    FOREIGN KEY (vacante_id) REFERENCES vacante(vacante_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

-- RF37: proyectos freelance guardados por un freelancer
CREATE TABLE proyecto_guardado (
    perfil_id INT NOT NULL,
    proyecto_id INT NOT NULL,
    fecha_guardado DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (perfil_id, proyecto_id),
    FOREIGN KEY (perfil_id) REFERENCES perfil(perfil_id) ON DELETE CASCADE ON UPDATE CASCADE,
    FOREIGN KEY (proyecto_id) REFERENCES proyecto(proyecto_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

