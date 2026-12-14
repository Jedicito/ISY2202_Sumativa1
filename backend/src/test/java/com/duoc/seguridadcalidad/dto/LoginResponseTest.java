package com.duoc.seguridadcalidad.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.RecordComponent;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginResponseTest {

    @Test
    @DisplayName("Responde token, usuario y roles; nunca la contraseña")
    void datos() {
        LoginResponse r = new LoginResponse("token-jwt", "admin", List.of("ROLE_ADMIN"));

        assertThat(r.token()).isEqualTo("token-jwt");
        assertThat(r.username()).isEqualTo("admin");
        assertThat(r.roles()).containsExactly("ROLE_ADMIN");
        assertThat(LoginResponse.class.getRecordComponents())
                .extracting(RecordComponent::getName)
                .containsExactly("token", "username", "roles");
    }
}
