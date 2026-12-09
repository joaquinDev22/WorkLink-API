package com.example.Proyecto_Final_Progra3.util;

import java.text.Normalizer;
import java.util.*;

/**
 * RF36 / RF38: calcula la coincidencia entre las habilidades de un postulante y las tecnologías que pide una vacante.
 * La comparación ignora mayúsculas, acentos y espacios extremos ("Node.js" == "node.js", "Diseño" == "diseno").
 * Porcentaje = habilidades requeridas que el postulante tiene / habilidades requeridas, redondeado al entero.
 */
public final class MatchHabilidades {

    private MatchHabilidades() {}

    public record Resultado(int porcentaje, List<String> coincidentes, List<String> faltantes) {}

    public static Resultado calcular(Collection<String> habilidadesPostulante, Collection<String> requeridasVacante) {
        Set<String> delPostulante = new HashSet<>();
        if (habilidadesPostulante != null) {
            habilidadesPostulante.stream().map(MatchHabilidades::normalizar).filter(s -> !s.isEmpty()).forEach(delPostulante::add);
        }
        // Se conserva el texto original de la vacante para mostrarlo, sin repetidos
        Map<String, String> requeridas = new LinkedHashMap<>();
        if (requeridasVacante != null) {
            for (String r : requeridasVacante) {
                String clave = normalizar(r);
                if (!clave.isEmpty()) requeridas.putIfAbsent(clave, r.trim());
            }
        }
        if (requeridas.isEmpty()) {
            return new Resultado(0, List.of(), List.of());
        }
        List<String> coincidentes = new ArrayList<>();
        List<String> faltantes = new ArrayList<>();
        requeridas.forEach((clave, original) -> (delPostulante.contains(clave) ? coincidentes : faltantes).add(original));
        int porcentaje = (int) Math.round(100.0 * coincidentes.size() / requeridas.size());
        return new Resultado(porcentaje, List.copyOf(coincidentes), List.copyOf(faltantes));
    }

    static String normalizar(String texto) {
        if (texto == null) return "";
        String sinAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
