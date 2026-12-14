package com.duoc.seguridadcalidad.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.security.JwtService;
import com.jayway.jsonpath.JsonPath;

/**
 * APIs de comentarios sobre la base H2 de pruebas. En el evento 1 ya
 * comentaron jugador2 (5 estrellas) y admin (4 estrellas); jugador1 no.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DatosDePrueba
class ComentarioControllerTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    private String bearer(String usuario) {
        return "Bearer " + jwtService.generarToken(usuario, List.of("ROLE_USER"));
    }

    private MockMultipartHttpServletRequestBuilder publicar(long evento, String usuario, String texto, String estrellas) {
        MockMultipartHttpServletRequestBuilder peticion = multipart("/eventos/" + evento + "/comentarios");
        peticion.param("texto", texto).param("estrellas", estrellas)
                .header(HttpHeaders.AUTHORIZATION, bearer(usuario));
        return peticion;
    }

    @Test
    @DisplayName("Lista los comentarios del evento, del más reciente al más antiguo, con su promedio")
    void listar() throws Exception {
        mockMvc.perform(get("/eventos/1/comentarios").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.promedio").value(4.5))
                .andExpect(jsonPath("$.comentarios[0].autor").value("admin"))
                .andExpect(jsonPath("$.comentarios[1].autor").value("jugador2"));
    }

    @Test
    @DisplayName("Comentarios de un evento inexistente: 404")
    void listarEventoInexistente() throws Exception {
        mockMvc.perform(get("/eventos/99/comentarios").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Publicar un comentario válido responde 201 y aparece primero en la lista")
    void publicarValido() throws Exception {
        mockMvc.perform(publicar(1, "jugador1", "¡Muy buen torneo! Volvería sin duda.", "5"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/eventos/1/comentarios").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.comentarios[0].autor").value("jugador1"))
                .andExpect(jsonPath("$.comentarios[0].texto").value("¡Muy buen torneo! Volvería sin duda."));
    }

    @Test
    @DisplayName("El autor se toma del token: no se puede publicar a nombre de otro usuario")
    void autorDelToken() throws Exception {
        mockMvc.perform(publicar(1, "jugador1", "Intento hacerme pasar por admin", "1")
                        .param("autor", "admin").param("usuario", "admin").param("username", "admin"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/eventos/1/comentarios").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andExpect(jsonPath("$.comentarios[0].autor").value("jugador1"));
    }

    @Test
    @DisplayName("Un segundo comentario del mismo usuario en el mismo evento: 400 con el motivo")
    void duplicado() throws Exception {
        mockMvc.perform(publicar(1, "jugador2", "Otro comentario", "3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Ya publicaste tu comentario en este evento."));
    }

    @Test
    @DisplayName("Estrellas fuera de rango: 400 con un mensaje para el usuario")
    void estrellasInvalidas() throws Exception {
        mockMvc.perform(publicar(1, "jugador1", "Texto", "9"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("La valoración debe ser de 1 a 5 estrellas."));
    }

    @Test
    @DisplayName("Publicar en un evento que no existe: 404")
    void eventoInexistente() throws Exception {
        mockMvc.perform(publicar(99, "jugador1", "Texto", "4")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Publicar sin token: 401")
    void sinToken() throws Exception {
        mockMvc.perform(multipart("/eventos/1/comentarios").param("texto", "Texto").param("estrellas", "4"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Comentario con foto PNG: se guarda y luego se puede ver con su tipo correcto")
    void conFoto() throws Exception {
        MockMultipartHttpServletRequestBuilder peticion = publicar(1, "jugador1", "Con foto", "4");
        peticion.file(new MockMultipartFile("foto", "mi-foto.png", "image/png", PNG));
        mockMvc.perform(peticion).andExpect(status().isCreated());

        String lista = mockMvc.perform(get("/eventos/1/comentarios").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andExpect(jsonPath("$.comentarios[0].conFoto").value(true))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(lista, "$.comentarios[0].id");

        byte[] foto = mockMvc.perform(get("/comentarios/" + id + "/foto").header(HttpHeaders.AUTHORIZATION, bearer("jugador2")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(foto).isEqualTo(PNG);
    }

    @Test
    @DisplayName("Foto de un comentario que no tiene foto: 404")
    void sinFoto() throws Exception {
        String lista = mockMvc.perform(get("/eventos/1/comentarios").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(lista, "$.comentarios[0].id");

        mockMvc.perform(get("/comentarios/" + id + "/foto").header(HttpHeaders.AUTHORIZATION, bearer("jugador1")))
                .andExpect(status().isNotFound());
    }
}
