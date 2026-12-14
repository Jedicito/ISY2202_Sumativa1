package com.duoc.seguridadcalidad.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComentarioTest {

    @Test
    @DisplayName("El constructor guarda todos los datos del comentario")
    void constructor() {
        Usuario autor = EntidadesPrueba.usuario(2, "jugador1", "USER");
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 1, 20, 0);

        Comentario c = new Comentario(3L, autor, "¡Qué buen torneo en Ñuñoa!", 5, "foto.png",
                "https://youtu.be/abcdefghijk", fecha);

        assertThat(c.getId()).isNull();
        assertThat(c.getEventoId()).isEqualTo(3L);
        assertThat(c.getUsuario()).isSameAs(autor);
        assertThat(c.getTexto()).isEqualTo("¡Qué buen torneo en Ñuñoa!");
        assertThat(c.getEstrellas()).isEqualTo(5);
        assertThat(c.getFoto()).isEqualTo("foto.png");
        assertThat(c.getVideoUrl()).isEqualTo("https://youtu.be/abcdefghijk");
        assertThat(c.getFecha()).isEqualTo(fecha);
    }

    @Test
    @DisplayName("JPA puede crearlo vacío para cargarlo desde la base de datos")
    void constructorJpa() {
        assertThat(new Comentario().getId()).isNull();
    }
}
