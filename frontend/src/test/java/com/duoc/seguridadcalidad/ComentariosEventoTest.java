package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComentariosEventoTest {

    @Test
    @DisplayName("Conserva el promedio, el total y la lista de comentarios")
    void conComentarios() {
        ComentariosEvento c = DatosPrueba.comentariosEvento();

        assertThat(c.promedio()).isEqualTo(4.5);
        assertThat(c.total()).isEqualTo(2);
        assertThat(c.comentarios()).hasSize(2);
    }

    @Test
    @DisplayName("Un evento sin comentarios no tiene promedio")
    void sinComentarios() {
        ComentariosEvento c = DatosPrueba.sinComentarios();

        assertThat(c.promedio()).isNull();
        assertThat(c.total()).isZero();
        assertThat(c.comentarios()).isEmpty();
    }
}
