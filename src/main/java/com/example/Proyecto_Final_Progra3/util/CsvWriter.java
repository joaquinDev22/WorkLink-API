package com.example.Proyecto_Final_Progra3.util;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * RF38: arma un CSV compatible con Excel en español (separador ';', UTF-8 con BOM, fin de línea CRLF).
 * Escapa comillas y separadores, y neutraliza la inyección de fórmulas (celdas que empiezan con = + - @).
 */
public final class CsvWriter {

    public static final char SEPARADOR = ';';
    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private final StringBuilder sb = new StringBuilder();

    public CsvWriter fila(List<?> celdas) {
        for (int i = 0; i < celdas.size(); i++) {
            if (i > 0) sb.append(SEPARADOR);
            sb.append(celda(celdas.get(i)));
        }
        sb.append("\r\n");
        return this;
    }

    public byte[] toBytes() {
        byte[] cuerpo = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] salida = new byte[BOM.length + cuerpo.length];
        System.arraycopy(BOM, 0, salida, 0, BOM.length);
        System.arraycopy(cuerpo, 0, salida, BOM.length, cuerpo.length);
        return salida;
    }

    @Override
    public String toString() {
        return sb.toString();
    }

    static String celda(Object valor) {
        if (valor == null) return "";
        String texto = valor.toString();
        if (!texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0 && !(valor instanceof Number)) {
            texto = "'" + texto;   // CSV injection: Excel no lo evalúa como fórmula
        }
        boolean requiereComillas = texto.indexOf(SEPARADOR) >= 0 || texto.indexOf('"') >= 0
                || texto.indexOf('\n') >= 0 || texto.indexOf('\r') >= 0 || texto.indexOf(',') >= 0;
        return requiereComillas ? "\"" + texto.replace("\"", "\"\"") + "\"" : texto;
    }
}
