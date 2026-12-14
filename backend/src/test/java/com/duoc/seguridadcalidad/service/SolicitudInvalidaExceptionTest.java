package com.duoc.seguridadcalidad.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SolicitudInvalidaExceptionTest {

    @Test
    @DisplayName("Conserva el mensaje que se mostrará al usuario")
    void mensaje() {
        assertThat(new SolicitudInvalidaException("Escribe un comentario.")).hasMessage("Escribe un comentario.");
    }
}
