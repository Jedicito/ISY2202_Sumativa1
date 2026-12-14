package com.duoc.seguridadcalidad.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.duoc.seguridadcalidad.model.EntidadesPrueba;
import com.duoc.seguridadcalidad.model.Evento;

class EventoResumenTest {

    @Test
    @DisplayName("El resumen copia solo los datos públicos del evento")
    void desde() {
        Evento e = EntidadesPrueba.evento(1, "Copa Pixel Santiago");

        EventoResumen r = EventoResumen.desde(e);

        assertThat(r.id()).isEqualTo(1L);
        assertThat(r.nombre()).isEqualTo("Copa Pixel Santiago");
        assertThat(r.categoria()).isEqualTo("Torneo");
        assertThat(r.juego()).isEqualTo("League of Legends");
        assertThat(r.ciudad()).isEqualTo("Santiago");
        assertThat(r.fechaHora()).isEqualTo(e.getFechaHora());
        assertThat(r.destacado()).isTrue();
        assertThat(r.imagen()).isEqualTo("evento-1.jpg");
    }
}
