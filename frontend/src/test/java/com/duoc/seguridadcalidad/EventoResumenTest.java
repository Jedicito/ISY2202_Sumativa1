package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventoResumenTest {

    @Test
    @DisplayName("Conserva los datos del evento que entrega el backend")
    void datos() {
        LocalDateTime fecha = LocalDateTime.of(2027, 2, 6, 10, 0);
        EventoResumen e = new EventoResumen(3L, "LAN Party Sur", "LAN Party", "Counter-Strike 2", "Concepción",
                fecha, true, "evento-3.jpg");

        assertThat(e.id()).isEqualTo(3L);
        assertThat(e.nombre()).isEqualTo("LAN Party Sur");
        assertThat(e.categoria()).isEqualTo("LAN Party");
        assertThat(e.juego()).isEqualTo("Counter-Strike 2");
        assertThat(e.ciudad()).isEqualTo("Concepción");
        assertThat(e.fechaHora()).isEqualTo(fecha);
        assertThat(e.destacado()).isTrue();
        assertThat(e.imagen()).isEqualTo("evento-3.jpg");
    }
}
