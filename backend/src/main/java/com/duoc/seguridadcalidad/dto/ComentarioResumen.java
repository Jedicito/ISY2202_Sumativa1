package com.duoc.seguridadcalidad.dto;

import java.time.LocalDateTime;

import com.duoc.seguridadcalidad.model.Comentario;

/**
 * Datos de un comentario para mostrar en el detalle del evento.
 * No se entrega el nombre del archivo de la foto: solo si tiene foto.
 */
public record ComentarioResumen(
        Long id,
        String autor,
        String texto,
        int estrellas,
        boolean conFoto,
        String videoUrl,
        LocalDateTime fecha) {

    public static ComentarioResumen desde(Comentario c) {
        return new ComentarioResumen(c.getId(), c.getUsuario().getUsername(), c.getTexto(),
                c.getEstrellas(), c.getFoto() != null, c.getVideoUrl(), c.getFecha());
    }
}
