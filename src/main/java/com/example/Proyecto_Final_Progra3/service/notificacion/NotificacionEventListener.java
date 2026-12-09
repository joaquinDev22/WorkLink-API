package com.example.Proyecto_Final_Progra3.service.notificacion;

import com.example.Proyecto_Final_Progra3.events.*;
import com.example.Proyecto_Final_Progra3.model.PerfilEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.EmpresaEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.EstadoPostulacion;
import com.example.Proyecto_Final_Progra3.model.enterprise.PostulacionVacanteEntity;
import com.example.Proyecto_Final_Progra3.model.enterprise.RecruiterEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.proyecto.PostulacionProyectoEntity;
import com.example.Proyecto_Final_Progra3.model.freelance.proyecto.ProyectoEntity;
import com.example.Proyecto_Final_Progra3.model.notificacion.TipoNotificacion;
import com.example.Proyecto_Final_Progra3.repository.enterprise.PostulacionVacanteRepository;
import com.example.Proyecto_Final_Progra3.repository.enterprise.RecruiterRepository;
import com.example.Proyecto_Final_Progra3.repository.freelance.PostulacionProyectoRepository;
import com.example.Proyecto_Final_Progra3.repository.freelance.ProyectoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * RF35: traduce los eventos de dominio (patrón Observer) en notificaciones in-app.
 * Corre dentro de la transacción del caso de uso: si la operación se revierte, la notificación también;
 * en cambio, un error al generar el aviso se registra en el log y no revierte la operación.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacionEventListener {

    private final INotificacionService notificaciones;
    private final PostulacionVacanteRepository postulacionVacanteRepository;
    private final RecruiterRepository recruiterRepository;
    private final PostulacionProyectoRepository postulacionProyectoRepository;
    private final ProyectoRepository proyectoRepository;

    @EventListener
    @Transactional
    public void onPostulacionRegistrada(PostulacionVacanteRegistradaEvent event) {
        seguro("onPostulacionRegistrada", () -> {
            postulacionVacanteRepository.findById(event.postulacionId()).ifPresent(p -> {
                EmpresaEntity empresa = p.getVacante().getEmpresa();
                String titulo = "Nueva postulación a " + p.getVacante().getPuesto();
                String mensaje = nombre(p) + " se postuló a tu vacante \"" + p.getVacante().getPuesto() + "\".";
                notificaciones.notificar(empresa.getPerfil(), TipoNotificacion.POSTULACION_RECIBIDA, titulo, mensaje, "/enterprise/dashboard");
                for (RecruiterEntity r : recruiterRepository.findByEmpresa_Id(empresa.getId())) {
                    notificaciones.notificar(r.getPerfil(), TipoNotificacion.POSTULACION_RECIBIDA, titulo, mensaje, "/enterprise/postulantes");
                }
            });
        });
    }

    @EventListener
    @Transactional
    public void onEstadoPostulacionCambiado(EstadoPostulacionCambiadoEvent event) {
        seguro("onEstadoPostulacionCambiado", () -> {
            // ENTREVISTA_AGENDADA tiene su propio evento con fecha y hora: no se duplica el aviso
            if (event.nuevoEstado() == EstadoPostulacion.ENTREVISTA_AGENDADA) return;
            postulacionVacanteRepository.findById(event.postulacionId()).ifPresent(p -> {
                String puesto = p.getVacante().getPuesto();
                String mensaje = switch (event.nuevoEstado()) {
                    case VISUALIZADO -> "La empresa revisó tu postulación a \"" + puesto + "\".";
                    case RECHAZADO -> "Tu postulación a \"" + puesto + "\" no avanzó en esta oportunidad. ¡Seguí postulándote!";
                    default -> "Tu postulación a \"" + puesto + "\" cambió de estado.";
                };
                notificaciones.notificar(perfilPostulante(p), TipoNotificacion.ESTADO_POSTULACION,
                        "Novedades de tu postulación", mensaje, "/enterprise/mis-postulaciones");
            });
        });
    }

    @EventListener
    @Transactional
    public void onEntrevistaAgendada(EntrevistaAgendadaEvent event) {
        seguro("onEntrevistaAgendada", () -> {
            postulacionVacanteRepository.findById(event.postulacionId()).ifPresent(p ->
                    notificaciones.notificar(perfilPostulante(p), TipoNotificacion.ENTREVISTA_AGENDADA,
                            "Entrevista agendada",
                            "Tenés una entrevista para \"" + p.getVacante().getPuesto() + "\" el " + event.fecha() + " a las " + event.hora() + ".",
                            "/enterprise/entrevistas"));
        });
    }

    @EventListener
    @Transactional
    public void onPropuesta(PropuestaProyectoEvent event) {
        seguro("onPropuesta", () -> {
            postulacionProyectoRepository.findById(event.postulacionProyectoId()).ifPresent(prop -> {
                ProyectoEntity proyecto = prop.getProyecto();
                if (event.tipo() == PropuestaProyectoEvent.Tipo.RECIBIDA) {
                    PerfilEntity cliente = proyecto.getClient() != null ? proyecto.getClient().getPerfil() : null;
                    notificaciones.notificar(cliente, TipoNotificacion.PROPUESTA_RECIBIDA,
                            "Nueva propuesta para " + proyecto.getNombreProyecto(),
                            nombre(prop) + " envió una propuesta por " + pesos(prop.getCosto()) + ".",
                            "/freelance/proyecto/" + proyecto.getId() + "/propuestas");
                } else {
                    notificaciones.notificar(prop.getEmployee().getPerfil(), TipoNotificacion.PROPUESTA_ACEPTADA,
                            "¡Tu propuesta fue aceptada!",
                            "El cliente te adjudicó el proyecto \"" + proyecto.getNombreProyecto() + "\".",
                            "/freelance/mis-trabajos");
                }
            });
        });
    }

    @EventListener
    @Transactional
    public void onPagoConfirmado(PagoConfirmadoEvent event) {
        seguro("onPagoConfirmado", () -> {
            proyectoRepository.findById(event.proyectoId()).ifPresent(proyecto -> {
                if (proyecto.getFreelancer() == null) return;
                notificaciones.notificar(proyecto.getFreelancer().getPerfil(), TipoNotificacion.PAGO_ACREDITADO,
                        "Pago acreditado",
                        "El cliente pagó " + pesos(event.monto()) + " del proyecto \"" + proyecto.getNombreProyecto() + "\".",
                        "/freelance/finanzas");
            });
        });
    }

    // Un aviso nunca debe impedir la operación que lo originó: cualquier error se registra y se descarta
    private static void seguro(String handler, Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            log.error("Notificación descartada en {}: {}", handler, e.toString());
        }
    }

    private static PerfilEntity perfilPostulante(PostulacionVacanteEntity p) {
        return p.getEmployee() != null ? p.getEmployee().getPerfil() : null;
    }

    private static String nombre(PostulacionVacanteEntity p) {
        return p.getEmployee() == null ? "Un postulante" : p.getEmployee().getNombre() + " " + p.getEmployee().getApellido();
    }

    private static String nombre(PostulacionProyectoEntity p) {
        return p.getEmployee() == null ? "Un freelancer" : p.getEmployee().getNombre() + " " + p.getEmployee().getApellido();
    }

    private static String pesos(BigDecimal monto) {
        return "$" + NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR")).format(monto == null ? BigDecimal.ZERO : monto);
    }
}
