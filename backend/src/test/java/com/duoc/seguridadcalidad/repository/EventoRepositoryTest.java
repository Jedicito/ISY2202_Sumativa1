package com.duoc.seguridadcalidad.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Sort;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.model.Evento;

/**
 * Búsqueda de eventos con filtros opcionales, sobre la base H2 de pruebas
 * (3 eventos: Copa Pixel Santiago, Retro Fest Valparaíso y LAN Party Sur).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DatosDePrueba
class EventoRepositoryTest {

    @Autowired
    private EventoRepository eventoRepository;

    private List<String> buscar(String nombre, String categoria, String juego, String ciudad, LocalDate fecha) {
        return eventoRepository
                .findAll(EventoRepository.filtrar(nombre, categoria, juego, ciudad, fecha), Sort.by("fechaHora"))
                .stream()
                .map(Evento::getNombre)
                .toList();
    }

    @Test
    @DisplayName("Sin filtros: todos los eventos, ordenados por fecha")
    void sinFiltros() {
        assertThat(buscar(null, null, null, null, null))
                .containsExactly("Copa Pixel Santiago", "Retro Fest Valparaíso", "LAN Party Sur");
    }

    @Test
    @DisplayName("Filtros vacíos o solo con espacios se ignoran")
    void filtrosVacios() {
        assertThat(buscar("", "  ", "", "   ", null)).hasSize(3);
    }

    @Test
    @DisplayName("Por parte del nombre")
    void porNombre() {
        assertThat(buscar("Copa", null, null, null, null)).containsExactly("Copa Pixel Santiago");
    }

    @Test
    @DisplayName("Por categoría")
    void porCategoria() {
        assertThat(buscar(null, "LAN Party", null, null, null)).containsExactly("LAN Party Sur");
    }

    @Test
    @DisplayName("Por juego")
    void porJuego() {
        assertThat(buscar(null, null, "Counter", null, null)).containsExactly("LAN Party Sur");
    }

    @Test
    @DisplayName("Por ciudad, sin importar los espacios sobrantes")
    void porCiudad() {
        assertThat(buscar(null, null, null, "  Santiago  ", null)).containsExactly("Copa Pixel Santiago");
    }

    @Test
    @DisplayName("Por fecha: todo el día seleccionado")
    void porFecha() {
        assertThat(buscar(null, null, null, null, LocalDate.of(2027, 1, 16))).containsExactly("Retro Fest Valparaíso");
        assertThat(buscar(null, null, null, null, LocalDate.of(2027, 1, 17))).isEmpty();
    }

    @Test
    @DisplayName("Varios filtros a la vez se combinan (todos deben cumplirse)")
    void combinados() {
        assertThat(buscar(null, "Torneo", null, "Santiago", null)).containsExactly("Copa Pixel Santiago");
        assertThat(buscar(null, "Torneo", null, "Concepción", null)).isEmpty();
    }

    @Test
    @DisplayName("Inyección SQL: el texto se envía como parámetro y no altera la consulta")
    void inyeccionSql() {
        assertThat(buscar("' OR '1'='1", null, null, null, null)).isEmpty();
        assertThat(buscar("x'; DROP TABLE evento; --", null, null, null, null)).isEmpty();
        assertThat(buscar(null, null, null, null, null)).hasSize(3);
    }
}
