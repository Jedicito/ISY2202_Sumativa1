package com.duoc.seguridadcalidad.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.model.Comentario;

/** Consultas de comentarios sobre la base H2 de pruebas. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DatosDePrueba
class ComentarioRepositoryTest {

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @DisplayName("Los comentarios de un evento vienen del más reciente al más antiguo, con su autor")
    void porEventoOrdenados() {
        List<Comentario> comentarios = comentarioRepository.findByEventoIdOrderByFechaDesc(1L);

        assertThat(comentarios).extracting(c -> c.getUsuario().getUsername()).containsExactly("admin", "jugador2");
        assertThat(comentarioRepository.findByEventoIdOrderByFechaDesc(2L)).isEmpty();
    }

    @Test
    @DisplayName("Detecta si un usuario ya comentó un evento")
    void yaComento() {
        assertThat(comentarioRepository.existsByEventoIdAndUsuarioUsername(1L, "jugador2")).isTrue();
        assertThat(comentarioRepository.existsByEventoIdAndUsuarioUsername(1L, "jugador1")).isFalse();
        assertThat(comentarioRepository.existsByEventoIdAndUsuarioUsername(3L, "jugador2")).isFalse();
    }

    @Test
    @DisplayName("Guarda un comentario nuevo con texto en español tal como se escribió")
    void guardar() {
        Comentario nuevo = new Comentario(2L, usuarioRepository.findByUsername("jugador1").orElseThrow(),
                "¡Nos vemos en Valparaíso! Año tras año mejora.", 5, null, null, LocalDateTime.now());

        Comentario guardado = comentarioRepository.saveAndFlush(nuevo);

        assertThat(guardado.getId()).isNotNull();
        assertThat(comentarioRepository.findById(guardado.getId()).orElseThrow().getTexto())
                .isEqualTo("¡Nos vemos en Valparaíso! Año tras año mejora.");
    }
}
