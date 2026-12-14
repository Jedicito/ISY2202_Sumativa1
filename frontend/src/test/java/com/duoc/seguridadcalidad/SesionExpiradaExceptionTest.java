package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SesionExpiradaExceptionTest {

    @Test
    @DisplayName("Indica que la sesión expiró, sin detalles técnicos")
    void mensaje() {
        assertThat(new SesionExpiradaException()).hasMessage("Sesión expirada").hasNoCause();
    }
}
