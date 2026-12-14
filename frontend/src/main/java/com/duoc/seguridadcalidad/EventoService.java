package com.duoc.seguridadcalidad;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

/** Llamadas a la capa backend. */
@Service
public class EventoService {

    private final RestTemplate restTemplate;
    private final String backendUrl;
    private final TokenStore tokenStore;

    public EventoService(@Value("${backend.url}") String backendUrl, TokenStore tokenStore,
                         RestTemplate restTemplate) {
        this.backendUrl = backendUrl;
        this.tokenStore = tokenStore;
        this.restTemplate = restTemplate;
    }

    /** API pública: lista o busca eventos. Los filtros vacíos se omiten. */
    public List<EventoResumen> buscar(String nombre, String categoria, String juego,
                                      String ciudad, LocalDate fecha) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(backendUrl).path("/eventos");
        agregar(uri, "nombre", nombre);
        agregar(uri, "categoria", categoria);
        agregar(uri, "juego", juego);
        agregar(uri, "ciudad", ciudad);
        if (fecha != null) {
            uri.queryParam("fecha", fecha.toString());
        }
        EventoResumen[] eventos = restTemplate.getForObject(uri.encode().build().toUri(), EventoResumen[].class);
        return eventos == null ? List.of() : Arrays.asList(eventos);
    }

    /** API privada: detalle de un evento, enviando el token JWT de la sesión del usuario. */
    public EventoDetalle detalle(Long id) {
        return getPrivado("/eventos/" + id, EventoDetalle.class);
    }

    /** API privada: comentarios del evento y su valoración promedio. */
    public ComentariosEvento comentarios(Long eventoId) {
        return getPrivado("/eventos/" + eventoId + "/comentarios", ComentariosEvento.class);
    }

    /**
     * API privada: publica el comentario del usuario de la sesión.
     * Las reglas (largo del texto, estrellas, tipo de foto, link de YouTube) las valida el backend.
     */
    public void publicarComentario(Long eventoId, String texto, int estrellas, String videoUrl, MultipartFile foto) {
        MultiValueMap<String, Object> cuerpo = new LinkedMultiValueMap<>();
        cuerpo.add("texto", texto);
        cuerpo.add("estrellas", String.valueOf(estrellas));
        if (StringUtils.hasText(videoUrl)) {
            cuerpo.add("videoUrl", videoUrl.trim());
        }
        if (foto != null && !foto.isEmpty()) {
            cuerpo.add("foto", comoArchivo(foto));
        }

        HttpHeaders headers = headersConToken();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        try {
            restTemplate.postForEntity(backendUrl + "/eventos/" + eventoId + "/comentarios",
                    new HttpEntity<>(cuerpo, headers), Void.class);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new SesionExpiradaException();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        } catch (HttpClientErrorException.BadRequest e) {
            ErrorRespuesta error = e.getResponseBodyAs(ErrorRespuesta.class);
            throw new ComentarioRechazadoException(error != null && error.error() != null
                    ? error.error() : "No se pudo publicar el comentario. Revisa los datos.");
        }
    }

    /** API privada: foto de un comentario (solo image/jpeg o image/png). */
    public ResponseEntity<byte[]> fotoComentario(Long comentarioId) {
        ResponseEntity<byte[]> respuesta = exchangePrivado("/comentarios/" + comentarioId + "/foto", byte[].class);
        MediaType tipo = MediaType.IMAGE_PNG.equals(respuesta.getHeaders().getContentType())
                ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(tipo).body(respuesta.getBody());
    }

    private <T> T getPrivado(String ruta, Class<T> tipo) {
        return exchangePrivado(ruta, tipo).getBody();
    }

    /** GET a una API privada con el token de la sesión. 401 → sesión expirada; 404 → no encontrado. */
    private <T> ResponseEntity<T> exchangePrivado(String ruta, Class<T> tipo) {
        try {
            return restTemplate.exchange(backendUrl + ruta, HttpMethod.GET,
                    new HttpEntity<Void>(headersConToken()), tipo);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new SesionExpiradaException();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private HttpHeaders headersConToken() {
        String token = tokenStore.getToken();
        if (token == null) {
            throw new SesionExpiradaException();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    /** Copia la foto recibida para reenviarla al backend con su nombre de archivo. */
    private static ByteArrayResource comoArchivo(MultipartFile foto) {
        try {
            String nombre = foto.getOriginalFilename();
            return new ByteArrayResource(foto.getBytes()) {
                @Override
                public String getFilename() {
                    return nombre;
                }
            };
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la foto", e);
        }
    }

    private static void agregar(UriComponentsBuilder uri, String nombre, String valor) {
        if (StringUtils.hasText(valor)) {
            uri.queryParam(nombre, valor.trim());
        }
    }

    /** Cuerpo de error del backend: {"error": "mensaje"}. */
    public record ErrorRespuesta(String error) {
    }
}
