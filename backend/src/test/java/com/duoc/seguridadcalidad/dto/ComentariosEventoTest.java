package com.duoc.seguridadcalidad.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComentariosEventoTest {

    @Test
    @DisplayName("Agrupa el promedio, el total y los comentarios")
    void datos() {
        ComentariosEvento c = new ComentariosEvento(4.5, 2, List.of());

        assertThat(c.promedio()).isEqualTo(4.5);
        assertThat(c.total()).isEqualTo(2);
        assertThat(c.comentarios()).isEmpty();
    }
}
