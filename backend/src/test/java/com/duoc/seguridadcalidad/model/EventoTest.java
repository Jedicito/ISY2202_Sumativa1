package com.duoc.seguridadcalidad.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventoTest {

    @Test
    @DisplayName("Expone todos los datos del evento")
    void datos() {
        Evento e = EntidadesPrueba.evento(1, "Copa Pixel Santiago");

        assertThat(e.getId()).isEqualTo(1L);
        assertThat(e.getNombre()).isEqualTo("Copa Pixel Santiago");
        assertThat(e.getCategoria()).isEqualTo("Torneo");
        assertThat(e.getJuego()).isEqualTo("League of Legends");
        assertThat(e.getCiudad()).isEqualTo("Santiago");
        assertThat(e.getDireccion()).contains("O'Higgins");
        assertThat(e.getFechaHora()).isEqualTo(LocalDateTime.of(2026, 12, 12, 15, 0));
        assertThat(e.getDescripcion()).isEqualTo("Torneo abierto 5 vs 5.");
        assertThat(e.getOrganizadores()).isEqualTo("Club de Esports Santiago");
        assertThat(e.getExpositores()).isEqualTo("Casters invitados");
        assertThat(e.isEstacionamiento()).isTrue();
        assertThat(e.isLocomocion()).isTrue();
        assertThat(e.isComida()).isFalse();
        assertThat(e.isAlojamiento()).isFalse();
        assertThat(e.isDestacado()).isTrue();
        assertThat(e.getImagen()).isEqualTo("evento-1.jpg");
    }
}
