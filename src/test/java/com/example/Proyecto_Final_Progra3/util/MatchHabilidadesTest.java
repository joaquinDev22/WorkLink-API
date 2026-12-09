package com.example.Proyecto_Final_Progra3.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** RF36 / RF38: cálculo de coincidencia de habilidades (sin base de datos). */
class MatchHabilidadesTest {

    @Test
    @DisplayName("Dado un postulante con 2 de 3 tecnologías, cuando se calcula el match, entonces es 67 % y separa coincidentes de faltantes")
    void porcentajeRedondeado() {
        var r = MatchHabilidades.calcular(List.of("Java", "MySQL", "Figma"), List.of("Java", "Spring Boot", "MySQL"));
        assertEquals(67, r.porcentaje());
        assertEquals(List.of("Java", "MySQL"), r.coincidentes());
        assertEquals(List.of("Spring Boot"), r.faltantes());
    }

    @Test
    @DisplayName("Dada una diferencia de mayúsculas, acentos o espacios, cuando se compara, entonces cuenta como la misma habilidad")
    void normalizaTexto() {
        var r = MatchHabilidades.calcular(List.of("  node.JS ", "diseno ux"), List.of("Node.js", "Diseño  UX"));
        assertEquals(100, r.porcentaje());
        assertTrue(r.faltantes().isEmpty());
    }

    @Test
    @DisplayName("Dada una vacante sin tecnologías, cuando se calcula el match, entonces es 0 % y no se recomienda")
    void vacanteSinEtiquetas() {
        assertEquals(0, MatchHabilidades.calcular(List.of("Java"), List.of()).porcentaje());
        assertEquals(0, MatchHabilidades.calcular(List.of("Java"), null).porcentaje());
    }

    @Test
    @DisplayName("Dadas etiquetas repetidas en la vacante, cuando se calcula, entonces se cuentan una sola vez")
    void sinRepetidos() {
        var r = MatchHabilidades.calcular(List.of("Java"), List.of("Java", "java", "Go"));
        assertEquals(50, r.porcentaje());
        assertEquals(List.of("Java"), r.coincidentes());
    }

    @Test
    @DisplayName("Dado un postulante sin habilidades, cuando se calcula, entonces es 0 % y todas faltan")
    void postulanteSinHabilidades() {
        var r = MatchHabilidades.calcular(null, List.of("Java", "Go"));
        assertEquals(0, r.porcentaje());
        assertEquals(List.of("Java", "Go"), r.faltantes());
    }
}
