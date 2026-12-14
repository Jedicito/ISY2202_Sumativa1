package com.duoc.seguridadcalidad.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.security.JwtService;

/** APIs de eventos: búsqueda pública y detalle privado. */
@SpringBootTest
@AutoConfigureMockMvc
@DatosDePrueba
class EventoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    private String bearer() {
        return "Bearer " + jwtService.generarToken("jugador1", List.of("ROLE_USER"));
    }

    @Test
    @DisplayName("Lista todos los eventos ordenados por fecha")
    void lista() throws Exception {
        mockMvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].nombre").value("Copa Pixel Santiago"))
                .andExpect(jsonPath("$[2].nombre").value("LAN Party Sur"));
    }

    @Test
    @DisplayName("La lista pública solo entrega el resumen: el detalle completo requiere iniciar sesión")
    void listaSoloResumen() throws Exception {
        mockMvc.perform(get("/eventos"))
                .andExpect(jsonPath("$[0].descripcion").doesNotExist())
                .andExpect(jsonPath("$[0].direccion").doesNotExist());
    }

    @Test
    @DisplayName("Filtra por categoría y por fecha")
    void filtros() throws Exception {
        mockMvc.perform(get("/eventos").param("categoria", "Torneo"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Copa Pixel Santiago"));
        mockMvc.perform(get("/eventos").param("fecha", "2027-02-06"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("LAN Party Sur"));
    }

    @Test
    @DisplayName("Una fecha con formato inválido responde 400")
    void fechaInvalida() throws Exception {
        mockMvc.perform(get("/eventos").param("fecha", "12-12-2026")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Detalle con token: entrega todos los datos del evento")
    void detalle() throws Exception {
        mockMvc.perform(get("/eventos/1").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Copa Pixel Santiago"))
                .andExpect(jsonPath("$.direccion").value("Av. Libertador Bernardo O'Higgins 1450, Santiago Centro"))
                .andExpect(jsonPath("$.organizadores").value("Club de Esports Santiago"))
                .andExpect(jsonPath("$.estacionamiento").value(true))
                .andExpect(jsonPath("$.alojamiento").value(false));
    }

    @Test
    @DisplayName("Detalle de un evento que no existe: 404")
    void detalleInexistente() throws Exception {
        mockMvc.perform(get("/eventos/99").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNotFound());
    }
}
