package com.duoc.seguridadcalidad.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.duoc.seguridadcalidad.model.Comentario;
import com.duoc.seguridadcalidad.model.EntidadesPrueba;

class ComentarioResumenTest {

    @Test
    @DisplayName("Muestra el autor por su nombre de usuario e indica si tiene foto")
    void conFoto() {
        Comentario c = EntidadesPrueba.comentario(7, EntidadesPrueba.usuario(2, "jugador1", "USER"), 4,
                "0f8fad5b-d9cb-469f-a165-70867728950e.png");

        ComentarioResumen r = ComentarioResumen.desde(c);

        assertThat(r.id()).isEqualTo(7L);
        assertThat(r.autor()).isEqualTo("jugador1");
        assertThat(r.texto()).isEqualTo(c.getTexto());
        assertThat(r.estrellas()).isEqualTo(4);
        assertThat(r.conFoto()).isTrue();
        assertThat(r.videoUrl()).isNull();
        assertThat(r.fecha()).isEqualTo(c.getFecha());
    }

    @Test
    @DisplayName("Sin foto, conFoto es falso")
    void sinFoto() {
        Comentario c = EntidadesPrueba.comentario(8, EntidadesPrueba.usuario(3, "jugador2", "USER"), 5, null);

        assertThat(ComentarioResumen.desde(c).conFoto()).isFalse();
    }

    @Test
    @DisplayName("Privacidad: no expone el id ni la contraseña del autor, ni el nombre del archivo de la foto")
    void noExponeDatosInternos() {
        assertThat(ComentarioResumen.class.getRecordComponents())
                .extracting(RecordComponent::getName)
                .doesNotContain("password", "usuarioId", "foto");
    }
}
