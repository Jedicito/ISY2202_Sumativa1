package com.duoc.seguridadcalidad.dto;

import java.util.List;

/** Comentarios de un evento y su valoración promedio (null si no hay comentarios). */
public record ComentariosEvento(Double promedio, int total, List<ComentarioResumen> comentarios) {
}
