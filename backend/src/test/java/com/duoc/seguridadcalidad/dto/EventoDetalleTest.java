package com.duoc.seguridadcalidad.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.duoc.seguridadcalidad.model.EntidadesPrueba;
import com.duoc.seguridadcalidad.model.Evento;

class EventoDetalleTest {

    @Test
    @DisplayName("El detalle copia todos los datos del evento, incluidos los servicios")
    void desde() {
        Evento e = EntidadesPrueba.evento(1, "Copa Pixel Santiago");

        EventoDetalle d = EventoDetalle.desde(e);

        assertThat(d.id()).isEqualTo(1L);
        assertThat(d.nombre()).isEqualTo("Copa Pixel Santiago");
        assertThat(d.categoria()).isEqualTo("Torneo");
        assertThat(d.juego()).isEqualTo("League of Legends");
        assertThat(d.ciudad()).isEqualTo("Santiago");
        assertThat(d.direccion()).isEqualTo(e.getDireccion());
        assertThat(d.fechaHora()).isEqualTo(e.getFechaHora());
        assertThat(d.descripcion()).isEqualTo("Torneo abierto 5 vs 5.");
        assertThat(d.organizadores()).isEqualTo("Club de Esports Santiago");
        assertThat(d.expositores()).isEqualTo("Casters invitados");
        assertThat(d.estacionamiento()).isTrue();
        assertThat(d.locomocion()).isTrue();
        assertThat(d.comida()).isFalse();
        assertThat(d.alojamiento()).isFalse();
        assertThat(d.destacado()).isTrue();
        assertThat(d.imagen()).isEqualTo("evento-1.jpg");
    }
}
