package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/** Publicación de comentarios y entrega de fotos (sin levantar el servidor). */
@ExtendWith(MockitoExtension.class)
class ComentarioControllerTest {

    @Mock
    private EventoService eventoService;

    private ComentarioController controller;
    private RedirectAttributesModelMap flash;

    @BeforeEach
    void setUp() {
        controller = new ComentarioController(eventoService);
        flash = new RedirectAttributesModelMap();
    }

    @AfterEach
    void limpiarSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private String publicar(String texto, int estrellas) {
        return controller.publicar(1L, texto, estrellas, null, null, flash,
                new MockHttpServletRequest(), new MockHttpServletResponse());
    }

    @Test
    @DisplayName("Comentario publicado: vuelve al detalle con un mensaje de éxito")
    void publicado() {
        String vista = publicar("¡Muy buen evento!", 5);

        assertThat(vista).isEqualTo("redirect:/eventos/1#comentarios");
        assertThat(flash.getFlashAttributes().get("comentarioExito")).isEqualTo("Tu comentario fue publicado.");
        verify(eventoService).publicarComentario(1L, "¡Muy buen evento!", 5, null, null);
    }

    @Test
    @DisplayName("Comentario rechazado por el backend: vuelve al detalle mostrando el motivo")
    void rechazado() {
        doThrow(new ComentarioRechazadoException("Escribe un comentario."))
                .when(eventoService).publicarComentario(1L, "", 5, null, null);

        String vista = publicar("", 5);

        assertThat(vista).isEqualTo("redirect:/eventos/1#comentarios");
        assertThat(flash.getFlashAttributes().get("comentarioError")).isEqualTo("Escribe un comentario.");
    }

    @Test
    @DisplayName("Sesión expirada al publicar: se cierra la sesión y se pide iniciar sesión de nuevo")
    void sesionExpirada() {
        doThrow(new SesionExpiradaException()).when(eventoService).publicarComentario(1L, "texto", 4, null, null);

        String vista = publicar("texto", 4);

        assertThat(vista).isEqualTo("redirect:/login?expirada");
        assertThat(flash.getFlashAttributes()).isEmpty();
    }

    @Test
    @DisplayName("Foto de un comentario: se entrega tal como la prepara el servicio")
    void foto() {
        ResponseEntity<byte[]> respuesta = ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(new byte[] {1});
        when(eventoService.fotoComentario(7L)).thenReturn(respuesta);

        assertThat(controller.foto(7L)).isSameAs(respuesta);
    }

    @Test
    @DisplayName("Foto con la sesión expirada: responde 401 sin contenido")
    void fotoSesionExpirada() {
        when(eventoService.fotoComentario(7L)).thenThrow(new SesionExpiradaException());

        ResponseEntity<byte[]> respuesta = controller.foto(7L);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(respuesta.getBody()).isNull();
    }
}
