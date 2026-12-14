package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TokenStoreTest {

    @Test
    @DisplayName("Una sesión nueva no tiene token")
    void sinToken() {
        assertThat(new TokenStore().getToken()).isNull();
    }

    @Test
    @DisplayName("Guarda el token JWT del usuario de la sesión")
    void guardaToken() {
        TokenStore store = new TokenStore();

        store.setToken("token-jwt");

        assertThat(store.getToken()).isEqualTo("token-jwt");
    }

    @Test
    @DisplayName("Cada instancia (una por sesión, por @SessionScope) guarda su propio token")
    void tokenPorSesion() {
        TokenStore sesionJugador1 = new TokenStore();
        TokenStore sesionJugador2 = new TokenStore();

        sesionJugador1.setToken("token-jugador1");

        assertThat(sesionJugador2.getToken()).isNull();
    }
}
