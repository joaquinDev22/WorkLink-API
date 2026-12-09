package com.example.Proyecto_Final_Progra3.tfi;

import com.example.Proyecto_Final_Progra3.api.ApiTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.TipoNotificacion;
import com.example.Proyecto_Final_Progra3.service.notificacion.INotificacionService;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de aceptación (BDD Dado/Cuando/Entonces) de los 4 requisitos adicionales del TFI.
 * Corren contra MySQL real (bd_proyecto_final_test) y cada test se revierte al terminar.
 */
class RequisitosTfiApiTest extends ApiTestBase {

    @Autowired
    private INotificacionService notificacionService;

    @Autowired
    private PlatformTransactionManager txManager;

    private String vacanteJson(String puesto, String etiquetas) {
        return """
                {"puesto":"%s","descripcion":"Vacante TFI","finalizacion":"%s","ubicacion":"Remoto",
                 "tipoUbicacion":"REMOTO","tipoVacante":"FULL_TIME","salario":"1500000","etiquetas":%s}"""
                .formatted(puesto, LocalDate.now().plusDays(30), etiquetas);
    }

    /** Crea una vacante de demo_empresa y devuelve su id. */
    private int crearVacante(String puesto, String etiquetas) throws Exception {
        postJson(EMPRESA, "/api/v1/vacantes/me", vacanteJson(puesto, etiquetas)).andExpect(status().isOk());
        sincronizar();
        return id("select max(vacante_id) from vacante where empresa_id=?", empresaId);
    }

    private void postular(int vacanteId) throws Exception {
        call(POSTULANTE, multipart("/api/v1/vacantes/{v}/postulaciones/me", vacanteId).file(pdf("cv")).param("mensaje", "Me interesa"))
                .andExpect(status().isOk());
    }

    private int crearProyecto(String nombre) throws Exception {
        postJson(CLIENTE, "/api/v1/freelance/proyectos/me", """
                {"nombreProyecto":"%s","area":"IT","descripcion":"Proyecto TFI","presupuestoMax":300000,
                 "presupuestoMin":100000,"duracion":"2 meses","tipoPago":"POR_HITO","habilidades":["Java"]}""".formatted(nombre))
                .andExpect(status().isOk());
        sincronizar();
        return id("select max(proyecto_id) from proyecto where cliente_id=?", clienteId);
    }

    private long noLeidas(String usuario) throws Exception {
        String body = get(usuario, "/api/v1/notificaciones/me/no-leidas").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll("\\D", ""));
    }

    // =====================================================================================
    @Nested
    @DisplayName("RF35 - Centro de notificaciones in-app")
    class Notificaciones {

        @Test
        @DisplayName("Dado un postulante, cuando se postula a una vacante, entonces la empresa y su recruiter reciben POSTULACION_RECIBIDA")
        void postulacionNotificaEmpresaYRecruiter() throws Exception {
            int v = crearVacante("Dev Notificaciones", "[\"Java\"]");
            long antesEmpresa = noLeidas(EMPRESA), antesRecruiter = noLeidas(RECRUITER);

            postular(v);

            assertEquals(antesEmpresa + 1, noLeidas(EMPRESA));
            assertEquals(antesRecruiter + 1, noLeidas(RECRUITER));
            get(RECRUITER, "/api/v1/notificaciones/me").andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].tipo").value("POSTULACION_RECIBIDA"))
                    .andExpect(jsonPath("$[0].titulo", containsString("Dev Notificaciones")))
                    .andExpect(jsonPath("$[0].leida").value(false))
                    .andExpect(jsonPath("$[0].enlace").value("/enterprise/postulantes"));
        }

        @Test
        @DisplayName("Dada una postulación, cuando el recruiter la rechaza, entonces el postulante recibe ESTADO_POSTULACION")
        void cambioDeEstadoNotificaPostulante() throws Exception {
            call(RECRUITER, put("/api/v1/vacantes/{v}/postulaciones/{p}/estado", vacante, postulacion).param("nuevoEstado", "RECHAZADO"))
                    .andExpect(status().isOk());

            get(POSTULANTE, "/api/v1/notificaciones/me").andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].tipo").value("ESTADO_POSTULACION"))
                    .andExpect(jsonPath("$[0].mensaje", containsString("no avanzó")));
        }

        @Test
        @DisplayName("Dado un proyecto abierto, cuando un freelancer envía una propuesta, entonces el cliente recibe PROPUESTA_RECIBIDA")
        void propuestaNotificaCliente() throws Exception {
            int p = crearProyecto("Proyecto Notificable");
            postJson(FREELANCER, "/api/v1/freelance/proyectos/{p}/postulaciones/me",
                    "{\"descripcion\":\"Lo hago\",\"costo\":150000,\"employeeId\":" + freelancerEmp + "}", p)
                    .andExpect(status().isOk());

            get(CLIENTE, "/api/v1/notificaciones/me").andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].tipo").value("PROPUESTA_RECIBIDA"))
                    .andExpect(jsonPath("$[0].enlace").value("/freelance/proyecto/" + p + "/propuestas"));
        }

        @Test
        @DisplayName("Dada una propuesta, cuando el cliente adjudica el proyecto, entonces el freelancer recibe PROPUESTA_ACEPTADA")
        void adjudicacionNotificaFreelancer() throws Exception {
            call(CLIENTE, put("/api/v1/freelance/proyectos/{p}/asignar", proyBuscando).param("employeeId", String.valueOf(freelancerEmp)))
                    .andExpect(status().isOk());

            get(FREELANCER, "/api/v1/notificaciones/me").andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].tipo").value("PROPUESTA_ACEPTADA"));
        }

        @Test
        @DisplayName("Dadas notificaciones sin leer, cuando el usuario marca una y luego todas, entonces el contador llega a 0")
        void marcarLeidas() throws Exception {
            postular(crearVacante("Dev Leidas", "[\"Java\"]"));
            postular(crearVacante("Dev Leidas 2", "[\"Go\"]"));
            Integer primera = id("select max(notificacion_id) from notificacion where perfil_id=?", empresaPerfil);

            call(EMPRESA, patch("/api/v1/notificaciones/{id}/leida", primera))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.leida").value(true));
            assertTrue(noLeidas(EMPRESA) > 0);

            call(EMPRESA, patch("/api/v1/notificaciones/me/leidas")).andExpect(status().isOk());
            assertEquals(0, noLeidas(EMPRESA));
        }

        @Test
        @DisplayName("Dada una notificación ajena, cuando otro usuario intenta marcarla, entonces responde 404 y no la modifica")
        void notificacionAjena404() throws Exception {
            postular(crearVacante("Dev Ajena", "[\"Java\"]"));
            Integer deLaEmpresa = id("select max(notificacion_id) from notificacion where perfil_id=?", empresaPerfil);

            call(POSTULANTE, patch("/api/v1/notificaciones/{id}/leida", deLaEmpresa)).andExpect(status().isNotFound());
            assertEquals(Boolean.FALSE, jdbc.queryForObject("select leida from notificacion where notificacion_id=?", Boolean.class, deLaEmpresa));
        }

        @Test
        @DisplayName("Dado un aviso que no se puede guardar, cuando se notifica, entonces no revierte la operación en curso")
        void falloAlNotificarNoRevierteLaOperacion() throws Exception {
            // Perfil inexistente: el INSERT viola la clave foránea
            PerfilEntity inexistente = PerfilEntity.builder().id(999_999_999).build();

            assertDoesNotThrow(() -> notificacionService.notificar(inexistente, TipoNotificacion.PAGO_ACREDITADO, "t", "m", null));
            // Se consulta la transacción en curso (la del test) sin abrir una nueva
            TransactionStatus enCurso = txManager.getTransaction(new DefaultTransactionDefinition());
            assertFalse(enCurso.isRollbackOnly(), "un aviso fallido no debe marcar la transacción para rollback");
            txManager.commit(enCurso);   // participa de la del test: no confirma nada

            // La misma transacción sigue operativa: la postulación se registra y genera su aviso
            long antes = noLeidas(EMPRESA);
            postular(crearVacante("Dev Aislamiento", "[\"Java\"]"));
            assertEquals(antes + 1, noLeidas(EMPRESA));
        }

        @Test
        @DisplayName("Dado un visitante sin sesión, cuando consulta notificaciones, entonces responde 401")
        void sinSesion401() throws Exception {
            get(null, "/api/v1/notificaciones/me").andExpect(status().isUnauthorized());
        }
    }

    // =====================================================================================
    @Nested
    @DisplayName("RF36 - Recomendación de vacantes por coincidencia de habilidades")
    class Recomendaciones {

        @Test
        @DisplayName("Dado un postulante con habilidades, cuando pide recomendaciones, entonces recibe vacantes ordenadas por % de match")
        void ordenadasPorMatch() throws Exception {
            // demo_postulante tiene Node.js, Git, Redis y CI/CD
            crearVacante("Match total", "[\"Node.js\",\"Git\"]");
            crearVacante("Match medio", "[\"Node.js\",\"Rust\"]");
            crearVacante("Sin match", "[\"Cobol\"]");

            String body = get(POSTULANTE, "/api/v1/vacantes/recomendadas?limite=50").andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].porcentajeMatch").value(100))
                    .andExpect(jsonPath("$[*].vacante.puesto", hasItems("Match total", "Match medio")))
                    .andExpect(jsonPath("$[*].vacante.puesto", not(hasItem("Sin match"))))
                    .andExpect(jsonPath("$[*].porcentajeMatch", everyItem(greaterThan(0))))
                    .andReturn().getResponse().getContentAsString();
            assertTrue(body.indexOf("Match total") < body.indexOf("Match medio"), "la de mayor match va primero");
        }

        @Test
        @DisplayName("Dada una vacante a la que ya se postuló, cuando pide recomendaciones, entonces no aparece")
        void excluyePostuladas() throws Exception {
            int v = crearVacante("Ya postulada", "[\"Node.js\",\"Git\"]");
            postular(v);
            get(POSTULANTE, "/api/v1/vacantes/recomendadas?limite=50").andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].vacante.vacanteId", not(hasItem(v))));
        }

        @Test
        @DisplayName("Dada una recomendación, entonces informa las habilidades coincidentes y las faltantes")
        void detallaHabilidades() throws Exception {
            crearVacante("Detalle match", "[\"Redis\",\"Kafka\"]");
            get(POSTULANTE, "/api/v1/vacantes/recomendadas?limite=50").andExpect(status().isOk())
                    .andExpect(jsonPath("$[?(@.vacante.puesto=='Detalle match')].porcentajeMatch").value(50))
                    .andExpect(jsonPath("$[?(@.vacante.puesto=='Detalle match')].habilidadesCoincidentes[0]").value("Redis"))
                    .andExpect(jsonPath("$[?(@.vacante.puesto=='Detalle match')].habilidadesFaltantes[0]").value("Kafka"));
        }

        @Test
        @DisplayName("Dado un usuario que no es postulante, cuando pide recomendaciones, entonces responde 403")
        void soloPostulantes() throws Exception {
            get(EMPRESA, "/api/v1/vacantes/recomendadas").andExpect(status().isForbidden());
        }
    }

    // =====================================================================================
    @Nested
    @DisplayName("RF37 - Vacantes y proyectos guardados")
    class Guardados {

        @Test
        @DisplayName("Dado un postulante, cuando guarda una vacante dos veces, entonces queda guardada una sola vez")
        void guardarVacanteIdempotente() throws Exception {
            int v = crearVacante("Para guardar", "[\"Java\"]");
            call(POSTULANTE, put("/api/v1/guardados/vacantes/{v}", v)).andExpect(status().isNoContent());
            call(POSTULANTE, put("/api/v1/guardados/vacantes/{v}", v)).andExpect(status().isNoContent());

            get(POSTULANTE, "/api/v1/guardados/me").andExpect(status().isOk())
                    .andExpect(jsonPath("$.vacantes[0].vacanteId").value(v))
                    .andExpect(jsonPath("$.vacantes[?(@.vacanteId==" + v + ")]", hasSize(1)));
            get(POSTULANTE, "/api/v1/guardados/me/ids").andExpect(jsonPath("$.vacantes", hasItem(v)));
        }

        @Test
        @DisplayName("Dada una vacante guardada, cuando el postulante la quita, entonces deja de aparecer")
        void quitarVacante() throws Exception {
            int v = crearVacante("Para quitar", "[\"Java\"]");
            call(POSTULANTE, put("/api/v1/guardados/vacantes/{v}", v)).andExpect(status().isNoContent());
            delete(POSTULANTE, "/api/v1/guardados/vacantes/{v}", v).andExpect(status().isNoContent());
            get(POSTULANTE, "/api/v1/guardados/me/ids").andExpect(jsonPath("$.vacantes", not(hasItem(v))));
        }

        @Test
        @DisplayName("Dada una vacante guardada, cuando la empresa la da de baja, entonces no se lista en guardados")
        void vacanteDadaDeBajaNoSeLista() throws Exception {
            int v = crearVacante("Se da de baja", "[\"Java\"]");
            call(POSTULANTE, put("/api/v1/guardados/vacantes/{v}", v)).andExpect(status().isNoContent());
            delete(EMPRESA, "/api/v1/vacantes/{v}", v).andExpect(status().is2xxSuccessful());
            sincronizar();
            get(POSTULANTE, "/api/v1/guardados/me").andExpect(jsonPath("$.vacantes[*].vacanteId", not(hasItem(v))));
        }

        @Test
        @DisplayName("Dado un freelancer, cuando guarda un proyecto abierto, entonces aparece en sus guardados")
        void guardarProyecto() throws Exception {
            call(FREELANCER, put("/api/v1/guardados/proyectos/{p}", proyBuscandoOtro)).andExpect(status().isNoContent());
            get(FREELANCER, "/api/v1/guardados/me").andExpect(status().isOk())
                    .andExpect(jsonPath("$.proyectos[*].proyectoId", hasItem(proyBuscandoOtro)));
        }

        @Test
        @DisplayName("Dado un proyecto en curso, cuando el freelancer intenta guardarlo, entonces responde 422")
        void proyectoNoAbierto422() throws Exception {
            call(FREELANCER, put("/api/v1/guardados/proyectos/{p}", proyEnCurso)).andExpect(status().isUnprocessableContent());
        }

        @Test
        @DisplayName("Dada una empresa o un cliente, cuando intenta guardar, entonces responde 403 (solo candidatos)")
        void rolIncorrecto403() throws Exception {
            call(EMPRESA, put("/api/v1/guardados/vacantes/{v}", vacante)).andExpect(status().isForbidden());
            call(CLIENTE, put("/api/v1/guardados/proyectos/{p}", proyBuscandoOtro)).andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Dada una vacante inexistente, cuando se intenta guardar, entonces responde 404")
        void inexistente404() throws Exception {
            call(POSTULANTE, put("/api/v1/guardados/vacantes/{v}", 999999)).andExpect(status().isNotFound());
        }
    }

    // =====================================================================================
    @Nested
    @DisplayName("RF38 - Exportación de postulantes a CSV")
    class ExportacionCsv {

        @Test
        @DisplayName("Dada una vacante con postulantes, cuando el recruiter exporta, entonces descarga un CSV con encabezado y una fila por postulante")
        void exportaCsv() throws Exception {
            int v = crearVacante("Dev Export", "[\"Node.js\",\"Kafka\"]");
            postular(v);

            byte[] bytes = get(RECRUITER, "/api/v1/vacantes/{v}/postulaciones/export", v)
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(new MediaType("text", "csv")))
                    .andExpect(header().string("Content-Disposition", containsString("postulantes-vacante-" + v + ".csv")))
                    .andReturn().getResponse().getContentAsByteArray();

            String csv = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);   // sin BOM
            String[] filas = csv.split("\r\n");
            assertEquals(2, filas.length, csv);
            assertTrue(filas[0].startsWith("Candidato;Email;Fecha de postulación;Estado;Coincidencia de habilidades (%)"));
            assertTrue(filas[1].contains(";PENDIENTE;50;Node.js;Kafka;"), filas[1]);
        }

        @Test
        @DisplayName("Dada una vacante sin postulantes, cuando se exporta, entonces el CSV tiene solo el encabezado")
        void vacanteVacia() throws Exception {
            int v = crearVacante("Sin postulantes", "[\"Java\"]");
            String csv = get(EMPRESA, "/api/v1/vacantes/{v}/postulaciones/export", v).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertEquals(1, csv.split("\r\n").length);
        }

        @Test
        @DisplayName("Dado un postulante, cuando intenta exportar los candidatos de una vacante, entonces responde 403")
        void postulanteNoPuede() throws Exception {
            get(POSTULANTE, "/api/v1/vacantes/{v}/postulaciones/export", vacante).andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Dada una vacante de otra empresa, cuando el recruiter intenta exportarla, entonces responde 403")
        void vacanteAjena403() throws Exception {
            Integer ajena = id("select min(vacante_id) from vacante where empresa_id<>?", empresaId);
            get(RECRUITER, "/api/v1/vacantes/{v}/postulaciones/export", ajena).andExpect(status().isForbidden());
        }
    }
}
