package com.duoc.seguridadcalidad.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.duoc.seguridadcalidad.dto.ComentariosEvento;
import com.duoc.seguridadcalidad.service.ComentarioService;
import com.duoc.seguridadcalidad.service.ComentarioService.FotoComentario;
import com.duoc.seguridadcalidad.service.SolicitudInvalidaException;

/** [Privadas] APIs de comentarios, valoraciones y fotos. Todas requieren token JWT. */
@RestController
public class ComentarioController {

    private final ComentarioService comentarioService;

    public ComentarioController(ComentarioService comentarioService) {
        this.comentarioService = comentarioService;
    }

    /** Comentarios de un evento y su valoración promedio. */
    @GetMapping("/eventos/{id}/comentarios")
    public ComentariosEvento listar(@PathVariable Long id) {
        return comentarioService.listar(id);
    }

    /** Publica el comentario del usuario del token. Responde 201 si se guardó. */
    @PostMapping(path = "/eventos/{id}/comentarios", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> publicar(@PathVariable Long id,
                                         @RequestParam(defaultValue = "") String texto,
                                         @RequestParam(defaultValue = "0") int estrellas,
                                         @RequestParam(required = false) String videoUrl,
                                         @RequestPart(required = false) MultipartFile foto,
                                         Authentication autenticacion) {
        comentarioService.publicar(id, autenticacion.getName(), texto, estrellas, videoUrl, foto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    /** Foto de un comentario. */
    @GetMapping("/comentarios/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        FotoComentario foto = comentarioService.obtenerFoto(id);
        return ResponseEntity.ok().contentType(foto.tipo()).body(foto.contenido());
    }

    /** Datos inválidos: 400 con un mensaje para mostrar al usuario. */
    @ExceptionHandler(SolicitudInvalidaException.class)
    public ResponseEntity<Map<String, String>> solicitudInvalida(SolicitudInvalidaException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}
