package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Llamadas del frontend a la API del backend. El backend se simula con un mock
 * del RestTemplate, así se prueban también sus respuestas de error.
 */
@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    private static final String BACKEND = "http://backend-prueba";
    private static final String TOKEN = "token-de-prueba";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private TokenStore tokenStore;

    private EventoService servicio;

    @BeforeEach
    void setUp() {
        servicio = new EventoService(BACKEND, tokenStore, restTemplate);
    }

    private static HttpClientErrorException error(HttpStatus estado) {
        return HttpClientErrorException.create(estado, estado.getReasonPhrase(), HttpHeaders.EMPTY, null, null);
    }

    /** Error 400 del backend con el cuerpo {"error": mensaje} ya convertido. */
    private static HttpClientErrorException error400(EventoService.ErrorRespuesta cuerpo) {
        HttpClientErrorException e = error(HttpStatus.BAD_REQUEST);
        e.setBodyConvertFunction(tipo -> cuerpo);
        return e;
    }

    // ------------------------------------------------------------------ buscar (API pública)

    @Test
    @DisplayName("Buscar sin filtros llama a /eventos y no envía token (API pública)")
    void buscarSinFiltros() {
        EventoResumen evento = DatosPrueba.eventoResumen(1, "Copa Pixel", LocalDateTime.of(2027, 1, 1, 10, 0), true);
        when(restTemplate.getForObject(any(URI.class), eq(EventoResumen[].class)))
                .thenReturn(new EventoResumen[] {evento});

        List<EventoResumen> resultado = servicio.buscar(null, null, null, null, null);

        assertThat(resultado).containsExactly(evento);
        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).getForObject(uri.capture(), eq(EventoResumen[].class));
        assertThat(uri.getValue()).hasToString(BACKEND + "/eventos");
        verifyNoInteractions(tokenStore);
    }

    @Test
    @DisplayName("Buscar envía solo los filtros informados, sin espacios sobrantes y codificados")
    void buscarConFiltros() {
        when(restTemplate.getForObject(any(URI.class), eq(EventoResumen[].class))).thenReturn(new EventoResumen[0]);

        servicio.buscar("  Copa Pixel ", "Torneo", "   ", "Valparaíso", LocalDate.of(2026, 12, 12));

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).getForObject(uri.capture(), eq(EventoResumen[].class));
        String url = uri.getValue().toString();
        assertThat(url).startsWith(BACKEND + "/eventos?")
                .contains("nombre=Copa%20Pixel")
                .contains("categoria=Torneo")
                .contains("ciudad=Valpara%C3%ADso")
                .contains("fecha=2026-12-12")
                .doesNotContain("juego=");
    }

    @Test
    @DisplayName("Si el backend responde vacío, la búsqueda devuelve una lista vacía")
    void buscarRespuestaVacia() {
        when(restTemplate.getForObject(any(URI.class), eq(EventoResumen[].class))).thenReturn(null);

        assertThat(servicio.buscar(null, null, null, null, null)).isEmpty();
    }

    // ------------------------------------------------------------------ detalle y comentarios (APIs privadas)

    @Test
    @DisplayName("El detalle se pide con el token JWT de la sesión en el header Authorization")
    @SuppressWarnings("unchecked")
    void detalleConToken() {
        EventoDetalle detalle = DatosPrueba.eventoDetalle(1);
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.exchange(eq(BACKEND + "/eventos/1"), eq(HttpMethod.GET), any(HttpEntity.class),
                eq(EventoDetalle.class))).thenReturn(ResponseEntity.ok(detalle));

        assertThat(servicio.detalle(1L)).isEqualTo(detalle);

        ArgumentCaptor<HttpEntity<Void>> peticion = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(eq(BACKEND + "/eventos/1"), eq(HttpMethod.GET), peticion.capture(),
                eq(EventoDetalle.class));
        assertThat(peticion.getValue().getHeaders().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer " + TOKEN);
    }

    @Test
    @DisplayName("Los comentarios del evento se piden con el token de la sesión")
    void comentarios() {
        ComentariosEvento comentarios = DatosPrueba.comentariosEvento();
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.exchange(eq(BACKEND + "/eventos/1/comentarios"), eq(HttpMethod.GET), any(HttpEntity.class),
                eq(ComentariosEvento.class))).thenReturn(ResponseEntity.ok(comentarios));

        assertThat(servicio.comentarios(1L)).isEqualTo(comentarios);
    }

    @Test
    @DisplayName("Sin token en la sesión no se llama al backend: la sesión se considera expirada")
    void sinTokenNoLlamaAlBackend() {
        when(tokenStore.getToken()).thenReturn(null);

        assertThatThrownBy(() -> servicio.detalle(1L)).isInstanceOf(SesionExpiradaException.class);
        verifyNoInteractions(restTemplate);
    }

    @Test
    @DisplayName("Token rechazado por el backend (401): sesión expirada")
    void tokenRechazado() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(EventoDetalle.class)))
                .thenThrow(error(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> servicio.detalle(1L)).isInstanceOf(SesionExpiradaException.class);
    }

    @Test
    @DisplayName("Evento inexistente (404 del backend): el frontend responde 404")
    void eventoInexistente() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(EventoDetalle.class)))
                .thenThrow(error(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> servicio.detalle(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ------------------------------------------------------------------ publicar comentario

    @Test
    @DisplayName("Publicar envía texto, estrellas, video y foto en multipart con el token")
    @SuppressWarnings("unchecked")
    void publicarCompleto() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        MockMultipartFile foto = new MockMultipartFile("foto", "mi-foto.png", "image/png", PNG);

        servicio.publicarComentario(1L, "¡Excelente evento en Ñuñoa!", 5, "  https://youtu.be/abcdefghijk ", foto);

        ArgumentCaptor<HttpEntity<MultiValueMap<String, Object>>> peticion = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq(BACKEND + "/eventos/1/comentarios"), peticion.capture(), eq(Void.class));
        MultiValueMap<String, Object> cuerpo = peticion.getValue().getBody();
        assertThat(cuerpo.getFirst("texto")).isEqualTo("¡Excelente evento en Ñuñoa!");
        assertThat(cuerpo.getFirst("estrellas")).isEqualTo("5");
        assertThat(cuerpo.getFirst("videoUrl")).isEqualTo("https://youtu.be/abcdefghijk");
        ByteArrayResource archivo = (ByteArrayResource) cuerpo.getFirst("foto");
        assertThat(archivo.getFilename()).isEqualTo("mi-foto.png");
        assertThat(archivo.getByteArray()).isEqualTo(PNG);
        HttpHeaders headers = peticion.getValue().getHeaders();
        assertThat(headers.getContentType()).isEqualTo(MediaType.MULTIPART_FORM_DATA);
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer " + TOKEN);
    }

    @Test
    @DisplayName("Sin video ni foto, el comentario se envía solo con texto y estrellas")
    @SuppressWarnings("unchecked")
    void publicarSoloTexto() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        MockMultipartFile vacia = new MockMultipartFile("foto", "", "application/octet-stream", new byte[0]);

        servicio.publicarComentario(1L, "Buen evento", 4, "   ", vacia);
        servicio.publicarComentario(2L, "Buen evento", 4, null, null);

        ArgumentCaptor<HttpEntity<MultiValueMap<String, Object>>> peticion = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq(BACKEND + "/eventos/1/comentarios"), peticion.capture(), eq(Void.class));
        assertThat(peticion.getValue().getBody()).containsOnlyKeys("texto", "estrellas");
    }

    @Test
    @DisplayName("Si la foto no se puede leer, el error se informa y no se envía nada")
    void fotoIlegible() throws IOException {
        MultipartFile foto = mock(MultipartFile.class);
        when(foto.isEmpty()).thenReturn(false);
        when(foto.getBytes()).thenThrow(new IOException("disco"));

        assertThatThrownBy(() -> servicio.publicarComentario(1L, "texto", 4, null, foto))
                .isInstanceOf(UncheckedIOException.class);
        verifyNoInteractions(restTemplate);
    }

    @Test
    @DisplayName("Comentario rechazado (400): se muestra el mensaje del backend")
    void comentarioRechazado() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.postForEntity(anyString(), any(), eq(Void.class)))
                .thenThrow(error400(new EventoService.ErrorRespuesta("La valoración debe ser de 1 a 5 estrellas.")));

        assertThatThrownBy(() -> servicio.publicarComentario(1L, "texto", 9, null, null))
                .isInstanceOf(ComentarioRechazadoException.class)
                .hasMessage("La valoración debe ser de 1 a 5 estrellas.");
    }

    @Test
    @DisplayName("Comentario rechazado sin mensaje del backend: se muestra un mensaje genérico")
    void comentarioRechazadoSinMensaje() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.postForEntity(anyString(), any(), eq(Void.class)))
                .thenThrow(error400(null))
                .thenThrow(error400(new EventoService.ErrorRespuesta(null)));

        assertThatThrownBy(() -> servicio.publicarComentario(1L, "texto", 4, null, null))
                .hasMessage("No se pudo publicar el comentario. Revisa los datos.");
        assertThatThrownBy(() -> servicio.publicarComentario(1L, "texto", 4, null, null))
                .hasMessage("No se pudo publicar el comentario. Revisa los datos.");
    }

    @Test
    @DisplayName("Publicar con el token vencido (401): sesión expirada")
    void publicarSesionExpirada() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.postForEntity(anyString(), any(), eq(Void.class))).thenThrow(error(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> servicio.publicarComentario(1L, "texto", 4, null, null))
                .isInstanceOf(SesionExpiradaException.class);
    }

    @Test
    @DisplayName("Publicar en un evento inexistente (404): el frontend responde 404")
    void publicarEventoInexistente() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.postForEntity(anyString(), any(), eq(Void.class))).thenThrow(error(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> servicio.publicarComentario(99L, "texto", 4, null, null))
                .isInstanceOf(ResponseStatusException.class);
    }

    // ------------------------------------------------------------------ foto de un comentario

    @Test
    @DisplayName("Foto PNG: se entrega con tipo image/png")
    void fotoPng() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.exchange(eq(BACKEND + "/comentarios/7/foto"), eq(HttpMethod.GET), any(HttpEntity.class),
                eq(byte[].class))).thenReturn(ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(PNG));

        ResponseEntity<byte[]> respuesta = servicio.fotoComentario(7L);

        assertThat(respuesta.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(respuesta.getBody()).isEqualTo(PNG);
    }

    @Test
    @DisplayName("Cualquier otro tipo de foto se entrega como image/jpeg (nunca un tipo elegido por el backend)")
    void fotoJpegPorDefecto() {
        when(tokenStore.getToken()).thenReturn(TOKEN);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(new byte[] {1, 2}));

        assertThat(servicio.fotoComentario(8L).getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
    }

    @Test
    @DisplayName("El cuerpo de error del backend conserva su mensaje")
    void errorRespuesta() {
        assertThat(new EventoService.ErrorRespuesta("mensaje").error()).isEqualTo("mensaje");
    }
}
