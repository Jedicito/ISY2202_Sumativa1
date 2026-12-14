package com.duoc.seguridadcalidad;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Configuración de Spring Security del sitio: rutas públicas y privadas,
 * login, CSRF y cabeceras de seguridad. El backend se reemplaza por mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
class WebSecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    /** Reemplaza al backend en el login (CustomAuthenticationProvider). */
    @MockitoBean
    private RestTemplate restTemplate;

    /** Reemplaza las llamadas a la API de eventos. */
    @MockitoBean
    private EventoService eventoService;

    private void backendAceptaLogin(String usuario, String rol) {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenReturn(new LoginResponse("token-jwt", usuario, List.of("ROLE_" + rol)));
    }

    private void eventoDisponible() {
        when(eventoService.detalle(1L)).thenReturn(DatosPrueba.eventoDetalle(1));
        when(eventoService.comentarios(1L)).thenReturn(DatosPrueba.comentariosEvento());
    }

    // ------------------------------------------------------------------ rutas públicas

    @ParameterizedTest(name = "{0} es pública")
    @ValueSource(strings = {"/", "/home", "/buscar", "/login", "/css/style.css", "/img/evento-1.jpg"})
    @DisplayName("Inicio, búsqueda, login y recursos estáticos se ven sin iniciar sesión")
    void rutasPublicas(String ruta) throws Exception {
        mockMvc.perform(get(ruta)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("El inicio muestra los eventos que entrega el backend")
    void inicioMuestraEventos() throws Exception {
        when(eventoService.buscar(null, null, null, null, null)).thenReturn(List.of(
                DatosPrueba.eventoResumen(1, "Copa Pixel Santiago", LocalDateTime.now().plusDays(7), true)));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(content().string(containsString("Copa Pixel Santiago")));
    }

    @Test
    @DisplayName("La búsqueda muestra los filtros aplicados")
    void busquedaMuestraFiltros() throws Exception {
        mockMvc.perform(get("/buscar").param("ciudad", "Concepción"))
                .andExpect(status().isOk())
                .andExpect(view().name("buscar"))
                .andExpect(content().string(containsString("Ciudad: Concepción")));
    }

    // ------------------------------------------------------------------ rutas privadas

    @ParameterizedTest(name = "{0} sin sesión lleva al login")
    @ValueSource(strings = {"/eventos/1", "/comentarios/1/foto"})
    @DisplayName("Las páginas privadas redirigen al login si no hay sesión")
    void rutasPrivadasPidenLogin(String ruta) throws Exception {
        mockMvc.perform(get(ruta))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("Publicar un comentario sin sesión lleva al login")
    void comentarioSinSesion() throws Exception {
        mockMvc.perform(multipart("/eventos/1/comentarios").param("texto", "Hola").param("estrellas", "4").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest(name = "{0} ({1}) ve el detalle")
    @CsvSource({"admin, ADMIN", "jugador1, USER", "jugador2, USER"})
    @DisplayName("Los tres usuarios, con cualquier rol, acceden al detalle en igualdad de condiciones")
    void usuariosVenDetalle(String usuario, String rol) throws Exception {
        eventoDisponible();

        mockMvc.perform(get("/eventos/1").with(user(usuario).roles(rol)))
                .andExpect(status().isOk())
                .andExpect(view().name("evento"))
                .andExpect(content().string(containsString("Copa Pixel Santiago")));
    }

    @Test
    @DisplayName("Si el token expiró, el detalle cierra la sesión y pide iniciar sesión de nuevo")
    void detalleConSesionExpirada() throws Exception {
        when(eventoService.detalle(1L)).thenThrow(new SesionExpiradaException());

        mockMvc.perform(get("/eventos/1").with(user("jugador1")))
                .andExpect(redirectedUrl("/login?expirada"));
    }

    // ------------------------------------------------------------------ login y logout

    @Test
    @DisplayName("Login correcto: queda autenticado con el rol entregado por el backend")
    void loginCorrecto() throws Exception {
        backendAceptaLogin("jugador1", "USER");

        mockMvc.perform(formLogin("/login").user("jugador1").password("clave-ficticia"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("jugador1").withRoles("USER"));
    }

    @Test
    @DisplayName("Después del login se vuelve al evento que el usuario quería ver")
    void loginVuelveAlEvento() throws Exception {
        backendAceptaLogin("jugador1", "USER");
        MockHttpSession sesion = new MockHttpSession();

        mockMvc.perform(get("/eventos/1").session(sesion)).andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/login").session(sesion).with(csrf())
                        .param("username", "jugador1").param("password", "clave-ficticia"))
                .andExpect(redirectedUrlPattern("http://localhost/eventos/1*"));
    }

    @Test
    @DisplayName("Login incorrecto: vuelve al formulario con error, sin autenticar")
    void loginIncorrecto() throws Exception {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));

        mockMvc.perform(formLogin("/login").user("jugador1").password("incorrecta"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Backend caído: el login informa servicio no disponible, sin detalles técnicos")
    void loginServicioCaido() throws Exception {
        when(restTemplate.postForObject(anyString(), any(), eq(LoginResponse.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(formLogin("/login").user("jugador1").password("clave-ficticia"))
                .andExpect(redirectedUrl("/login?servicio"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Cerrar sesión vuelve al login con el mensaje correspondiente")
    void logout() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()).with(user("jugador1")))
                .andExpect(redirectedUrl("/login?logout"));
    }

    // ------------------------------------------------------------------ CSRF y cabeceras

    @Test
    @DisplayName("CSRF: un login sin token CSRF se rechaza (403)")
    void loginSinCsrf() throws Exception {
        mockMvc.perform(post("/login").param("username", "jugador1").param("password", "clave-ficticia"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CSRF: publicar un comentario sin token CSRF se rechaza (403), aunque haya sesión")
    void comentarioSinCsrf() throws Exception {
        mockMvc.perform(multipart("/eventos/1/comentarios").param("texto", "Hola").param("estrellas", "4")
                        .with(user("jugador1")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Con sesión y token CSRF, el comentario se envía al backend")
    void comentarioConCsrf() throws Exception {
        mockMvc.perform(multipart("/eventos/1/comentarios").param("texto", "Hola").param("estrellas", "4")
                        .with(user("jugador1")).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"));

        verify(eventoService).publicarComentario(1L, "Hola", 4, null, null);
    }

    @Test
    @DisplayName("Las respuestas incluyen las cabeceras de seguridad (CSP, anti-clickjacking, nosniff)")
    void cabecerasDeSeguridad() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
