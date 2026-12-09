package com.example.Proyecto_Final_Progra3.events;

/** RF35: un freelancer envió una propuesta o el cliente la aceptó. */
public record PropuestaProyectoEvent(Integer postulacionProyectoId, Tipo tipo) {
    public enum Tipo { RECIBIDA, ACEPTADA }
}
