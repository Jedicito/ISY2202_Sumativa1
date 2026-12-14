package com.duoc.seguridadcalidad.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** Lectura del token JWT en cada petición al backend. */
class JwtAuthenticationFilterTest {

    private final JwtService jwtService = new JwtService(60);
    private final JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwtService);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    /** Ejecuta el filtro y verifica que la petición siempre continúa su camino. */
    private Authentication filtrar(String authorization) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/eventos/1");
        if (authorization != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(request, new MockHttpServletResponse(), cadena);

        assertThat(cadena.getRequest()).isSameAs(request);
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    @DisplayName("Token válido: el usuario queda autenticado con sus roles, sin contraseña")
    void tokenValido() throws Exception {
        String token = jwtService.generarToken("admin", List.of("ROLE_ADMIN"));

        Authentication auth = filtrar("Bearer " + token);

        assertThat(auth.getName()).isEqualTo("admin");
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getCredentials()).isNull();
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Token sin roles: autenticado, pero sin permisos adicionales")
    void tokenSinRoles() throws Exception {
        String token = jwtService.generarToken("jugador1", null);

        Authentication auth = filtrar("Bearer " + token);

        assertThat(auth.getName()).isEqualTo("jugador1");
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("Sin header Authorization: la petición sigue como anónima")
    void sinHeader() throws Exception {
        assertThat(filtrar(null)).isNull();
    }

    @Test
    @DisplayName("Header que no es Bearer (por ejemplo Basic): se ignora")
    void otroEsquema() throws Exception {
        assertThat(filtrar("Basic YWRtaW46YWRtaW4=")).isNull();
    }

    @Test
    @DisplayName("Token inválido: la petición sigue como anónima y se limpia cualquier autenticación previa")
    void tokenInvalido() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.TestingAuthenticationToken("intruso", null, "ROLE_ADMIN"));

        assertThat(filtrar("Bearer token-falso")).isNull();
    }

    @Test
    @DisplayName("Token vacío después de Bearer: la petición sigue como anónima")
    void tokenVacio() throws Exception {
        assertThat(filtrar("Bearer ")).isNull();
    }
}
