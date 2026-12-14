package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.ExtendedModelMap;

/** Lógica de las páginas de inicio, búsqueda y detalle (sin levantar el servidor). */
@ExtendWith(MockitoExtension.class)
class HomeControllerTest {

    private static final String URL_PUBLICA = "http://sitio-prueba";

    @Mock
    private EventoService eventoService;

    private HomeController controller;
    private ExtendedModelMap model;

    @BeforeEach
    void setUp() {
        controller = new HomeController(eventoService, URL_PUBLICA);
        model = new ExtendedModelMap();
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Inicio: muestra solo los eventos futuros como próximos y los marcados como destacados")
    void home() {
        EventoResumen futuroDestacado = DatosPrueba.eventoResumen(1, "Futuro destacado", LocalDateTime.now().plusDays(10), true);
        EventoResumen futuroNormal = DatosPrueba.eventoResumen(2, "Futuro normal", LocalDateTime.now().plusDays(20), false);
        EventoResumen pasadoDestacado = DatosPrueba.eventoResumen(3, "Pasado destacado", LocalDateTime.now().minusDays(5), true);
        when(eventoService.buscar(null, null, null, null, null))
                .thenReturn(List.of(futuroDestacado, futuroNormal, pasadoDestacado));

        String vista = controller.home(model);

        assertThat(vista).isEqualTo("home");
        assertThat(model.get("proximos")).isEqualTo(List.of(futuroDestacado, futuroNormal));
        assertThat(model.get("destacados")).isEqualTo(List.of(futuroDestacado, pasadoDestacado));
    }

    @Test
    @DisplayName("Inicio sin eventos: listas vacías, sin errores")
    void homeSinEventos() {
        when(eventoService.buscar(null, null, null, null, null)).thenReturn(List.of());

        controller.home(model);

        assertThat((List<?>) model.get("proximos")).isEmpty();
        assertThat((List<?>) model.get("destacados")).isEmpty();
    }

    @Test
    @DisplayName("Búsqueda: muestra los filtros aplicados como texto, con la fecha en formato chileno")
    void buscarConFiltros() {
        LocalDate fecha = LocalDate.of(2026, 12, 12);
        List<EventoResumen> eventos = List.of(DatosPrueba.eventoResumen(1, "Copa", LocalDateTime.of(2026, 12, 12, 15, 0), true));
        when(eventoService.buscar(" Copa ", "Torneo", "", "Concepción", fecha)).thenReturn(eventos);

        String vista = controller.buscar(" Copa ", "Torneo", "", "Concepción", fecha, model);

        assertThat(vista).isEqualTo("buscar");
        assertThat(model.get("eventos")).isEqualTo(eventos);
        assertThat(model.get("filtros"))
                .isEqualTo(List.of("Nombre: Copa", "Categoría: Torneo", "Ciudad: Concepción", "Fecha: 12/12/2026"));
    }

    @Test
    @DisplayName("Búsqueda sin filtros: lista todos los eventos y no muestra filtros")
    void buscarSinFiltros() {
        when(eventoService.buscar(isNull(), isNull(), isNull(), isNull(), isNull())).thenReturn(List.of());

        controller.buscar(null, null, null, null, null, model);

        assertThat((List<?>) model.get("filtros")).isEmpty();
        verify(eventoService).buscar(null, null, null, null, null);
    }

    @Test
    @DisplayName("Detalle: carga el evento, sus comentarios y el enlace para compartir")
    void detalle() {
        when(eventoService.detalle(1L)).thenReturn(DatosPrueba.eventoDetalle(1));
        when(eventoService.comentarios(1L)).thenReturn(DatosPrueba.comentariosEvento());

        String vista = controller.detalle(1L, model, new TestingAuthenticationToken("jugador1", null),
                new MockHttpServletRequest(), new MockHttpServletResponse());

        assertThat(vista).isEqualTo("evento");
        assertThat(model.get("evento")).isEqualTo(DatosPrueba.eventoDetalle(1));
        assertThat(model.get("comentarios")).isEqualTo(DatosPrueba.comentariosEvento());
        assertThat(model.get("enlace")).isEqualTo(URL_PUBLICA + "/eventos/1");
        assertThat(model.get("yaComento")).isEqualTo(false);
    }

    @Test
    @DisplayName("Detalle: si el usuario ya comentó, se marca para ocultar el formulario")
    void detalleUsuarioYaComento() {
        when(eventoService.detalle(1L)).thenReturn(DatosPrueba.eventoDetalle(1));
        when(eventoService.comentarios(1L)).thenReturn(DatosPrueba.comentariosEvento());

        controller.detalle(1L, model, new TestingAuthenticationToken("jugador2", null),
                new MockHttpServletRequest(), new MockHttpServletResponse());

        assertThat(model.get("yaComento")).isEqualTo(true);
    }

    @Test
    @DisplayName("Detalle con la sesión expirada: se cierra la sesión y se pide iniciar sesión de nuevo")
    void detalleSesionExpirada() {
        when(eventoService.detalle(1L)).thenThrow(new SesionExpiradaException());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("jugador1", null));

        String vista = controller.detalle(1L, model, new TestingAuthenticationToken("jugador1", null),
                request, new MockHttpServletResponse());

        assertThat(vista).isEqualTo("redirect:/login?expirada");
        assertThat(request.getSession(false)).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
