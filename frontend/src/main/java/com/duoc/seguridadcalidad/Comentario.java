package com.duoc.seguridadcalidad;

import java.time.LocalDateTime;

/** Comentario de un evento, tal como lo entrega GET /eventos/{id}/comentarios del backend. */
public record Comentario(
        Long id,
        String autor,
        String texto,
        int estrellas,
        boolean conFoto,
        String videoUrl,
        LocalDateTime fecha) {
}
