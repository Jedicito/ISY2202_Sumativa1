package com.duoc.seguridadcalidad.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.security.JwtService;

/**
 * Protección de las APIs del backend: públicas, privadas con JWT y
 * de administración (solo ADMIN). Usa la base H2 de pruebas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DatosDePrueba
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String bearer(String usuario, String rol) {
        return "Bearer " + jwtService.generarToken(usuario, List.of("ROLE_" + rol));
    }

    @Test
    @DisplayName("GET /eventos es pública: responde sin token")
    void listaPublica() throws Exception {
        mockMvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    @DisplayName("POST /login es pública y no exige CSRF (API sin estado, el token viaja en un header)")
    void loginPublico() throws Exception {
        mockMvc.perform(post("/login").param("user", "jugador1").param("encryptedPass", "Clave-Prueba-2026"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0} sin token responde 401")
    @ValueSource(strings = {"/eventos/1", "/eventos/1/comentarios", "/comentarios/1/foto", "/ruta-que-no-existe"})
    @DisplayName("Las APIs privadas responden 401 sin token (no redirigen a un login)")
    void privadasSinToken(String ruta) throws Exception {
        mockMvc.perform(get(ruta)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Con un token válido se accede a la API privada")
    void privadaConToken() throws Exception {
        mockMvc.perform(get("/eventos/1").header(HttpHeaders.AUTHORIZATION, bearer("jugador1", "USER")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Token firmado con otra clave: 401")
    void tokenDeOtraClave() throws Exception {
        String ajeno = new JwtService(60).generarToken("admin", List.of("ROLE_ADMIN"));

        mockMvc.perform(get("/eventos/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + ajeno))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token vencido: 401")
    void tokenVencido() throws Exception {
        String vencido = new JwtService(-1).generarToken("jugador1", List.of("ROLE_USER"));

        mockMvc.perform(get("/eventos/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Autenticación Basic (usuario:clave en el header) no se acepta: 401")
    void basicNoAceptado() throws Exception {
        mockMvc.perform(get("/eventos/1").header(HttpHeaders.AUTHORIZATION, "Basic amp1Z2Fkb3IxOkNsYXZl"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Actuator: sin token 401, con rol USER 403, con rol ADMIN 200")
    void actuatorSoloAdmin() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, bearer("jugador1", "USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, bearer("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("El backend no crea sesiones: cada petición se valida solo con su token")
    void sinSesion() throws Exception {
        mockMvc.perform(get("/eventos/1").header(HttpHeaders.AUTHORIZATION, bearer("jugador1", "USER")))
                .andExpect(resultado -> assertThat(resultado.getRequest().getSession(false)).isNull());
    }

    @Test
    @DisplayName("Las contraseñas se comparan con BCrypt (hash con sal, nunca texto plano)")
    void bcrypt() {
        String hash = passwordEncoder.encode("Clave-Prueba-2026");

        assertThat(hash).startsWith("$2a$").isNotEqualTo("Clave-Prueba-2026");
        assertThat(passwordEncoder.encode("Clave-Prueba-2026")).isNotEqualTo(hash);
        assertThat(passwordEncoder.matches("Clave-Prueba-2026", hash)).isTrue();
        assertThat(passwordEncoder.matches("otra-clave", hash)).isFalse();
    }
}
