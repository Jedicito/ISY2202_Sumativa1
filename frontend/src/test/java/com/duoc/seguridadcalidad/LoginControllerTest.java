package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginControllerTest {

    @Test
    @DisplayName("La ruta /login muestra la página de inicio de sesión")
    void login() {
        assertThat(new LoginController().login()).isEqualTo("login");
    }
}
