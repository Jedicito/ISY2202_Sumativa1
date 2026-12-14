package com.duoc.seguridadcalidad.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MockMvc;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.security.JwtService;
import com.jayway.jsonpath.JsonPath;

import io.jsonwebtoken.Claims;

/**
 * API de login contra la base H2 de pruebas. Los 3 usuarios ficticios tienen
 * la contraseña de prueba "Clave-Prueba-2026" (ver datos-prueba.sql).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DatosDePrueba
@ExtendWith(OutputCaptureExtension.class)
class AuthControllerTest {

    private static final String CLAVE = "Clave-Prueba-2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    private String login(String usuario, String clave, int estadoEsperado) throws Exception {
        return mockMvc.perform(post("/login").param("user", usuario).param("encryptedPass", clave))
                .andExpect(status().is(estadoEsperado))
                .andReturn().getResponse().getContentAsString();
    }

    @ParameterizedTest(name = "{0} recibe un token con {1}")
    @CsvSource({"admin, ROLE_ADMIN", "jugador1, ROLE_USER", "jugador2, ROLE_USER"})
    @DisplayName("Los tres usuarios inician sesión con el mismo procedimiento y reciben un token con su rol")
    void loginCorrecto(String usuario, String rol) throws Exception {
        String respuesta = login(usuario, CLAVE, 200);

        String token = JsonPath.read(respuesta, "$.token");
        Claims claims = jwtService.validar(token);
        assertThat(claims.getSubject()).isEqualTo(usuario);
        assertThat(claims.get("roles", List.class)).containsExactly(rol);
        assertThat((String) JsonPath.read(respuesta, "$.username")).isEqualTo(usuario);
        List<String> roles = JsonPath.read(respuesta, "$.roles");
        assertThat(roles).containsExactly(rol);
    }

    @Test
    @DisplayName("La respuesta del login nunca incluye la contraseña")
    void respuestaSinContrasena() throws Exception {
        mockMvc.perform(post("/login").param("user", "jugador1").param("encryptedPass", CLAVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(content().string(not(containsString(CLAVE))));
    }

    @Test
    @DisplayName("Contraseña incorrecta: 401 con un mensaje genérico")
    void contrasenaIncorrecta() throws Exception {
        mockMvc.perform(post("/login").param("user", "jugador1").param("encryptedPass", "incorrecta"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales inválidas"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    @DisplayName("Usuario inexistente: misma respuesta que una contraseña incorrecta (no revela qué usuarios existen)")
    void noRevelaUsuarios() throws Exception {
        String usuarioExiste = login("jugador1", "incorrecta", 401);
        String usuarioNoExiste = login("usuario-que-no-existe", "incorrecta", 401);

        assertThat(usuarioNoExiste).isEqualTo(usuarioExiste);
    }

    @Test
    @DisplayName("El log registra los intentos sin la contraseña y sin permitir falsificar líneas")
    void logSeguro(CapturedOutput salida) throws Exception {
        login("jugador1\nLogin exitoso: usuario=admin", CLAVE, 401);
        login("jugador2", CLAVE, 200);

        assertThat(salida.getAll())
                .contains("Login fallido: usuario=jugador1_Login exitoso: usuario=admin")
                .contains("Login exitoso: usuario=jugador2")
                .doesNotContain(CLAVE)
                .doesNotContain("\nLogin exitoso: usuario=admin");
    }

    @Test
    @DisplayName("Nombres de usuario muy largos se recortan en el log a 50 caracteres")
    void logRecortaNombresLargos(CapturedOutput salida) throws Exception {
        login("b".repeat(80), CLAVE, 401);

        assertThat(salida.getAll()).contains("usuario=" + "b".repeat(50) + ",");
    }

    @Test
    @DisplayName("Sin usuario o sin contraseña: 400")
    void faltanDatos() throws Exception {
        mockMvc.perform(post("/login").param("user", "jugador1")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/login").param("encryptedPass", CLAVE)).andExpect(status().isBadRequest());
    }
}
