package com.duoc.seguridadcalidad.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(60);

    @Test
    @DisplayName("El token generado se valida y conserva el usuario y sus roles")
    void generarYValidar() {
        String token = jwtService.generarToken("jugador1", List.of("ROLE_USER"));

        Claims claims = jwtService.validar(token);

        assertThat(claims.getSubject()).isEqualTo("jugador1");
        assertThat(claims.get("roles", List.class)).containsExactly("ROLE_USER");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    @DisplayName("El token expira según la configuración (60 minutos)")
    void expiracion() {
        Claims claims = jwtService.validar(jwtService.generarToken("admin", List.of("ROLE_ADMIN")));

        long minutos = (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 60_000;
        assertThat(minutos).isEqualTo(60);
    }

    @Test
    @DisplayName("Un token modificado (por ejemplo, para cambiar el rol) se rechaza: la firma no coincide")
    void tokenModificado() {
        String token = jwtService.generarToken("jugador1", List.of("ROLE_USER"));
        String[] partes = token.split("\\.");
        String payloadFalso = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"jugador1\",\"roles\":[\"ROLE_ADMIN\"]}".getBytes());

        assertThatThrownBy(() -> jwtService.validar(partes[0] + "." + payloadFalso + "." + partes[2]))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Un token firmado con otra clave (otro servidor o un reinicio) se rechaza")
    void otraClave() {
        String deOtroServidor = new JwtService(60).generarToken("admin", List.of("ROLE_ADMIN"));

        assertThatThrownBy(() -> jwtService.validar(deOtroServidor)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Un token vencido se rechaza")
    void vencido() {
        JwtService conTokensVencidos = new JwtService(-1);
        String token = conTokensVencidos.generarToken("jugador1", List.of("ROLE_USER"));

        assertThatThrownBy(() -> conTokensVencidos.validar(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("Un texto que no es un token se rechaza")
    void textoInvalido() {
        assertThatThrownBy(() -> jwtService.validar("esto-no-es-un-token")).isInstanceOf(JwtException.class);
    }
}
