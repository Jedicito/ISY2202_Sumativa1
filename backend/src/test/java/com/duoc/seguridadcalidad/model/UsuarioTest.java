package com.duoc.seguridadcalidad.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UsuarioTest {

    @Test
    @DisplayName("Expone sus datos; la contraseña es un hash BCrypt, nunca texto plano")
    void datos() {
        Usuario u = EntidadesPrueba.usuario(2, "jugador1", "USER");

        assertThat(u.getId()).isEqualTo(2L);
        assertThat(u.getUsername()).isEqualTo("jugador1");
        assertThat(u.getRol()).isEqualTo("USER");
        assertThat(u.getPassword()).startsWith("$2a$");
    }

    @Test
    @DisplayName("No tiene setters: sus datos solo se cargan desde la base de datos")
    void sinSetters() {
        assertThat(Usuario.class.getMethods()).noneMatch(m -> m.getName().startsWith("set"));
    }
}
