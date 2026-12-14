package com.duoc.seguridadcalidad;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos ficticios para las pruebas del frontend. No corresponden a personas
 * reales. Incluyen tildes, ñ y apóstrofos para verificar que el sitio trata
 * igual cualquier texto en español.
 */
public final class DatosPrueba {

    private DatosPrueba() {
    }

    public static EventoResumen eventoResumen(long id, String nombre, LocalDateTime fechaHora, boolean destacado) {
        return new EventoResumen(id, nombre, "Torneo", "League of Legends", "Santiago",
                fechaHora, destacado, "evento-1.jpg");
    }

    public static EventoDetalle eventoDetalle(long id) {
        return new EventoDetalle(id, "Copa Pixel Santiago", "Torneo", "League of Legends", "Santiago",
                "Av. Libertador Bernardo O'Higgins 1450, Santiago Centro",
                LocalDateTime.of(2027, 1, 16, 15, 0),
                "Torneo abierto 5 vs 5 con premios para los tres primeros lugares.",
                "Club de Esports Santiago", "Casters invitados; charla de juego competitivo",
                true, true, true, false, true, "evento-1.jpg");
    }

    public static Comentario comentario(long id, String autor, int estrellas) {
        return new Comentario(id, autor, "Muy buena organización, ¡volvería! Año tras año mejora.",
                estrellas, false, null, LocalDateTime.of(2026, 11, 15, 18, 30));
    }

    /** Comentarios de jugador2 (5 estrellas) y admin (4 estrellas): promedio 4,5. */
    public static ComentariosEvento comentariosEvento() {
        return new ComentariosEvento(4.5, 2, List.of(comentario(1, "jugador2", 5), comentario(2, "admin", 4)));
    }

    public static ComentariosEvento sinComentarios() {
        return new ComentariosEvento(null, 0, List.of());
    }
}
