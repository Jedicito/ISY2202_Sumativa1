package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComentarioTest {

    @Test
    @DisplayName("Conserva los datos del comentario, incluido el texto con tildes y signos")
    void datos() {
        LocalDateTime fecha = LocalDateTime.of(2026, 11, 15, 18, 30);
        Comentario c = new Comentario(5L, "jugador1", "¡Qué buen evento en Ñuñoa!", 4, true,
                "https://youtu.be/abcdefghijk", fecha);

        assertThat(c.id()).isEqualTo(5L);
        assertThat(c.autor()).isEqualTo("jugador1");
        assertThat(c.texto()).isEqualTo("¡Qué buen evento en Ñuñoa!");
        assertThat(c.estrellas()).isEqualTo(4);
        assertThat(c.conFoto()).isTrue();
        assertThat(c.videoUrl()).isEqualTo("https://youtu.be/abcdefghijk");
        assertThat(c.fecha()).isEqualTo(fecha);
    }
}
