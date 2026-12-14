package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Login del frontend contra el backend. El backend se reemplaza por un mock
 * del RestTemplate: la prueba no necesita el backend levantado.
 */
@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class CustomAuthenticationProviderTest {

    private static final String BACKEND = "http://backend-prueba";
    private static final String CLAVE = "clave-ficticia-123";

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private TokenStore tokenStore;

    private CustomAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        provider = new CustomAuthenticationProvider(tokenStore, restTemplate, BACKEND);
    }

    private static Authentication intento(String usuario, String clave) {
        UsernamePasswordAuthenticationToken token = UsernamePasswordAuthenticationToken.unauthenticated(usuario, clave);
        token.setDetails(new WebAuthenticationDetails("10.0.0.1", null));
        return token;
    }

    private void backendResponde(LoginResponse respuesta) {
        when(restTemplate.postForObject(eq(BACKEND + "/login"), any(), eq(LoginResponse.class)))
                .thenReturn(respuesta);
    }

    @Test
    @DisplayName("Login correcto: queda autenticado con los roles del backend y el token se guarda en la sesión")
    void loginCorrecto() {
        backendResponde(new LoginResponse("token-jwt", "jugador1", List.of("ROLE_USER")));

        Authentication resultado = provider.authenticate(intento("jugador1", CLAVE));

        assertThat(resultado.isAuthenticated()).isTrue();
        assertThat(resultado.getName()).isEqualTo("jugador1");
        assertThat(resultado.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
        verify(tokenStore).setToken("token-jwt");
    }

    @Test
    @DisplayName("La contraseña no se conserva en la sesión después del login")
    void contrasenaNoSeConserva() {
        backendResponde(new LoginResponse("token-jwt", "jugador1", List.of("ROLE_USER")));

        Authentication resultado = provider.authenticate(intento("jugador1", CLAVE));

        assertThat(resultado.getCredentials()).isNull();
    }

    @Test
    @DisplayName("Envía al backend el usuario y la contraseña con los nombres que espera la API")
    @SuppressWarnings("unchecked")
    void enviaCredencialesAlBackend() {
        backendResponde(new LoginResponse("token-jwt", "jugador1", List.of("ROLE_USER")));

        provider.authenticate(intento("jugador1", CLAVE));

        ArgumentCaptor<Object> cuerpo = ArgumentCaptor.forClass(Object.class);
        verify(restTemplate).postForObject(eq(BACKEND + "/login"), cuerpo.capture(), eq(LoginResponse.class));
        MultiValueMap<String, String> enviado = (MultiValueMap<String, String>) cuerpo.getValue();
        assertThat(enviado.getFirst("user")).isEqualTo("jugador1");
        assertThat(enviado.getFirst("encryptedPass")).isEqualTo(CLAVE);
    }

    @Test
    @DisplayName("Si el backend no informa roles, el usuario queda sin permisos adicionales")
    void sinRoles() {
        backendResponde(new LoginResponse("token-jwt", "jugador2", null));

        Authentication resultado = provider.authenticate(intento("jugador2", CLAVE));

        assertThat(resultado.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("Credenciales rechazadas por el backend (401): error genérico, sin revelar el motivo")
    void credencialesRechazadas() {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));

        assertThatThrownBy(() -> provider.authenticate(intento("jugador1", "incorrecta")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Usuario o contraseña incorrectos");
        verify(tokenStore, never()).setToken(any());
    }

    @Test
    @DisplayName("Backend caído: se informa servicio no disponible, no credenciales incorrectas")
    void backendCaido() {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));

        assertThatThrownBy(() -> provider.authenticate(intento("jugador1", CLAVE)))
                .isInstanceOf(AuthenticationServiceException.class)
                .hasMessage("Servicio de autenticación no disponible");
    }

    @Test
    @DisplayName("Error 500 del backend: servicio no disponible")
    void errorDelBackend() {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(HttpServerErrorException.create(HttpStatus.INTERNAL_SERVER_ERROR, "Error", HttpHeaders.EMPTY, null, null));

        assertThatThrownBy(() -> provider.authenticate(intento("jugador1", CLAVE)))
                .isInstanceOf(AuthenticationServiceException.class);
    }

    @Test
    @DisplayName("Respuesta vacía del backend: no se autentica")
    void respuestaVacia() {
        backendResponde(null);

        assertThatThrownBy(() -> provider.authenticate(intento("jugador1", CLAVE)))
                .isInstanceOf(AuthenticationServiceException.class)
                .hasMessage("Respuesta de autenticación inválida");
    }

    @Test
    @DisplayName("Respuesta sin token: no se autentica")
    void respuestaSinToken() {
        backendResponde(new LoginResponse(null, "jugador1", List.of("ROLE_USER")));

        assertThatThrownBy(() -> provider.authenticate(intento("jugador1", CLAVE)))
                .isInstanceOf(AuthenticationServiceException.class);
        verify(tokenStore, never()).setToken(any());
    }

    @Test
    @DisplayName("El log registra el login sin la contraseña")
    void logSinContrasena(CapturedOutput salida) {
        backendResponde(new LoginResponse("token-jwt", "jugador1", List.of("ROLE_USER")));

        provider.authenticate(intento("jugador1", CLAVE));

        assertThat(salida.getAll()).contains("Login exitoso: usuario=jugador1, origen=10.0.0.1");
        assertThat(salida.getAll()).doesNotContain(CLAVE);
    }

    @Test
    @DisplayName("Un usuario con saltos de línea no puede falsificar entradas del log")
    void logNoFalsificable(CapturedOutput salida) {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));
        String malicioso = "jugador1\nLogin exitoso: usuario=admin";

        assertThatThrownBy(() -> provider.authenticate(intento(malicioso, CLAVE)))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(salida.getAll()).contains("usuario=jugador1_Login exitoso: usuario=admin");
        assertThat(salida.getAll()).doesNotContain("\nLogin exitoso: usuario=admin");
    }

    @Test
    @DisplayName("Nombres de usuario muy largos se recortan en el log a 50 caracteres")
    void logRecortaNombresLargos(CapturedOutput salida) {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));
        String largo = "a".repeat(80);

        assertThatThrownBy(() -> provider.authenticate(intento(largo, CLAVE)))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(salida.getAll()).contains("usuario=" + "a".repeat(50) + ",");
    }

    @Test
    @DisplayName("Sin datos de la petición, el origen se registra como desconocido")
    void origenDesconocido(CapturedOutput salida) {
        backendResponde(new LoginResponse("token-jwt", "jugador1", List.of("ROLE_USER")));

        provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("jugador1", CLAVE));

        assertThat(salida.getAll()).contains("origen=desconocido");
    }

    @Test
    @DisplayName("Solo atiende autenticaciones de usuario y contraseña")
    void supports() {
        assertThat(provider.supports(UsernamePasswordAuthenticationToken.class)).isTrue();
        assertThat(provider.supports(TestingAuthenticationToken.class)).isFalse();
    }
}
