package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ComentarioRechazadoExceptionTest {

    @Test
    @DisplayName("Conserva el motivo del rechazo para mostrarlo al usuario")
    void mensaje() {
        assertThat(new ComentarioRechazadoException("Escribe un comentario.")).hasMessage("Escribe un comentario.");
    }
}
