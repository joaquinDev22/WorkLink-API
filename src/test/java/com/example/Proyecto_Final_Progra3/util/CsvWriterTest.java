package com.example.Proyecto_Final_Progra3.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** RF38: formato del CSV exportado. */
class CsvWriterTest {

    @Test
    @DisplayName("Dadas celdas simples, cuando se arma una fila, entonces se separan con ';' y terminan en CRLF")
    void filaSimple() {
        assertEquals("a;1;\r\n", new CsvWriter().fila(Arrays.asList("a", 1, null)).toString());
    }

    @Test
    @DisplayName("Dada una celda con separador, comillas o saltos de línea, cuando se exporta, entonces va entre comillas y escapada")
    void escapa() {
        assertEquals("\"a;b\"", CsvWriter.celda("a;b"));
        assertEquals("\"dijo \"\"hola\"\"\"", CsvWriter.celda("dijo \"hola\""));
        assertEquals("\"línea1\nlínea2\"", CsvWriter.celda("línea1\nlínea2"));
        assertEquals("\"Java, Go\"", CsvWriter.celda("Java, Go"));
    }

    @Test
    @DisplayName("Dado un texto que empieza con =, +, - o @, cuando se exporta, entonces se neutraliza la fórmula (CSV injection)")
    void neutralizaFormulas() {
        assertEquals("'=1+1", CsvWriter.celda("=1+1"));
        assertEquals("\"'=HYPERLINK(\"\"x\"\")\"", CsvWriter.celda("=HYPERLINK(\"x\")"));
        assertEquals("'+54 223", CsvWriter.celda("+54 223"));
        assertEquals("'@usuario", CsvWriter.celda("@usuario"));
        assertEquals("-5", CsvWriter.celda(-5), "los números negativos no se tocan");
    }

    @Test
    @DisplayName("Cuando se generan los bytes, entonces empiezan con BOM UTF-8 para que Excel muestre bien los acentos")
    void bomUtf8() {
        byte[] bytes = new CsvWriter().fila(List.of("Postulación")).toBytes();
        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        assertEquals("Postulación\r\n", new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8));
    }
}
