package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventoDetalleTest {

    @Test
    @DisplayName("Conserva todos los datos del detalle, incluidos los servicios disponibles")
    void datos() {
        EventoDetalle e = DatosPrueba.eventoDetalle(1);

        assertThat(e.id()).isEqualTo(1L);
        assertThat(e.nombre()).isEqualTo("Copa Pixel Santiago");
        assertThat(e.categoria()).isEqualTo("Torneo");
        assertThat(e.juego()).isEqualTo("League of Legends");
        assertThat(e.ciudad()).isEqualTo("Santiago");
        assertThat(e.direccion()).contains("O'Higgins");
        assertThat(e.fechaHora()).isEqualTo(LocalDateTime.of(2027, 1, 16, 15, 0));
        assertThat(e.descripcion()).startsWith("Torneo abierto");
        assertThat(e.organizadores()).isEqualTo("Club de Esports Santiago");
        assertThat(e.expositores()).contains("Casters");
        assertThat(e.estacionamiento()).isTrue();
        assertThat(e.locomocion()).isTrue();
        assertThat(e.comida()).isTrue();
        assertThat(e.alojamiento()).isFalse();
        assertThat(e.destacado()).isTrue();
        assertThat(e.imagen()).isEqualTo("evento-1.jpg");
    }
}
