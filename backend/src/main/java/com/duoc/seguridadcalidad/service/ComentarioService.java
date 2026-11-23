package com.duoc.seguridadcalidad.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.duoc.seguridadcalidad.dto.ComentarioResumen;
import com.duoc.seguridadcalidad.dto.ComentariosEvento;
import com.duoc.seguridadcalidad.model.Comentario;
import com.duoc.seguridadcalidad.model.Usuario;
import com.duoc.seguridadcalidad.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.repository.EventoRepository;
import com.duoc.seguridadcalidad.repository.UsuarioRepository;

/** Comentarios, valoraciones y fotos de los eventos. */
@Service
public class ComentarioService {

    private static final int LARGO_MAXIMO_TEXTO = 500;
    private static final long TAMANO_MAXIMO_FOTO = 2L * 1024 * 1024;

    /** Solo links de video de YouTube: https://www.youtube.com/watch?v=ID o https://youtu.be/ID */
    private static final Pattern VIDEO_YOUTUBE = Pattern.compile(
            "^https://(www\\.)?(youtube\\.com/watch\\?v=|youtu\\.be/)[A-Za-z0-9_-]{11}$");

    /** Único formato de nombre de foto aceptado: el que genera el backend (UUID + extensión). */
    private static final Pattern NOMBRE_FOTO = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png)$");

    /** Firmas (primeros bytes) de los formatos aceptados. */
    private static final byte[] FIRMA_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private final ComentarioRepository comentarioRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Path directorioFotos;

    public ComentarioService(ComentarioRepository comentarioRepository,
                             EventoRepository eventoRepository,
                             UsuarioRepository usuarioRepository,
                             @Value("${app.fotos.directorio}") String directorioFotos) {
        this.comentarioRepository = comentarioRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
        // La carpeta viene de application.properties (configuración del servidor), no del usuario.
        this.directorioFotos = Path.of(directorioFotos).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directorioFotos);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta de fotos", e);
        }
    }

    /** Comentarios de un evento y su valoración promedio. */
    public ComentariosEvento listar(Long eventoId) {
        verificarEvento(eventoId);
        List<ComentarioResumen> comentarios = comentarioRepository.findByEventoIdOrderByFechaDesc(eventoId)
                .stream()
                .map(ComentarioResumen::desde)
                .toList();
        Double promedio = comentarios.isEmpty() ? null
                : Math.round(comentarios.stream().mapToInt(ComentarioResumen::estrellas).average().orElse(0) * 10) / 10.0;
        return new ComentariosEvento(promedio, comentarios.size(), comentarios);
    }

    /**
     * Publica el comentario del usuario autenticado. El autor se toma del token
     * JWT (parámetro username), nunca de los datos del formulario.
     */
    public void publicar(Long eventoId, String username, String texto, int estrellas,
                         String videoUrl, MultipartFile foto) {
        String textoLimpio = texto == null ? "" : texto.trim();
        if (textoLimpio.isEmpty()) {
            throw new SolicitudInvalidaException("Escribe un comentario.");
        }
        if (textoLimpio.length() > LARGO_MAXIMO_TEXTO) {
            throw new SolicitudInvalidaException("El comentario puede tener como máximo 500 caracteres.");
        }
        if (estrellas < 1 || estrellas > 5) {
            throw new SolicitudInvalidaException("La valoración debe ser de 1 a 5 estrellas.");
        }
        String video = StringUtils.hasText(videoUrl) ? videoUrl.trim() : null;
        if (video != null && !VIDEO_YOUTUBE.matcher(video).matches()) {
            throw new SolicitudInvalidaException(
                    "El video debe ser un link de YouTube: https://www.youtube.com/watch?v=... o https://youtu.be/...");
        }

        verificarEvento(eventoId);
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (comentarioRepository.existsByEventoIdAndUsuarioUsername(eventoId, username)) {
            throw new SolicitudInvalidaException("Ya publicaste tu comentario en este evento.");
        }

        String nombreFoto = guardarFoto(foto);

        // JPA arma un INSERT con parámetros: los datos del usuario nunca forman parte del SQL.
        try {
            comentarioRepository.save(new Comentario(eventoId, usuario, textoLimpio, estrellas,
                    nombreFoto, video, LocalDateTime.now()));
        } catch (DataIntegrityViolationException e) {
            borrarFoto(nombreFoto);
            throw new SolicitudInvalidaException("Ya publicaste tu comentario en este evento.");
        }
    }

    /** Contenido y tipo de la foto de un comentario. */
    public FotoComentario obtenerFoto(Long comentarioId) {
        Comentario comentario = comentarioRepository.findById(comentarioId)
                .filter(c -> c.getFoto() != null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Path archivo = rutaDentroDeFotos(comentario.getFoto());
        try {
            byte[] contenido = Files.readAllBytes(archivo);
            MediaType tipo = comentario.getFoto().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return new FotoComentario(contenido, tipo);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    /**
     * Guarda la foto (opcional) y devuelve el nombre con que quedó guardada.
     * El nombre lo genera el backend: el nombre original del archivo no se usa.
     */
    private String guardarFoto(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            return null;
        }
        if (foto.getSize() > TAMANO_MAXIMO_FOTO) {
            throw new SolicitudInvalidaException("La foto puede pesar como máximo 2 MB.");
        }
        try {
            byte[] contenido = foto.getBytes();
            String extension = extensionSegunContenido(contenido);
            if (extension == null) {
                throw new SolicitudInvalidaException("La foto debe ser JPG o PNG.");
            }
            String nombre = UUID.randomUUID() + "." + extension;
            Files.write(rutaDentroDeFotos(nombre), contenido, StandardOpenOption.CREATE_NEW);
            return nombre;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto", e);
        }
    }

    /**
     * Ruta de una foto, solo si el nombre tiene el formato generado por el backend
     * y la ruta resultante queda dentro de la carpeta de fotos.
     */
    private Path rutaDentroDeFotos(String nombre) {
        if (nombre == null || !NOMBRE_FOTO.matcher(nombre).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Path ruta = directorioFotos.resolve(nombre).normalize();
        if (!ruta.startsWith(directorioFotos)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ruta;
    }

    private void borrarFoto(String nombre) {
        if (nombre == null) {
            return;
        }
        try {
            Files.deleteIfExists(rutaDentroDeFotos(nombre));
        } catch (IOException e) {
            // Si no se puede borrar queda un archivo huérfano; no afecta al usuario.
        }
    }

    /** "jpg" o "png" según los primeros bytes del archivo; null si no es ninguno. */
    private static String extensionSegunContenido(byte[] contenido) {
        if (empiezaCon(contenido, FIRMA_PNG)) {
            return "png";
        }
        if (empiezaCon(contenido, FIRMA_JPG)) {
            return "jpg";
        }
        return null;
    }

    private static boolean empiezaCon(byte[] contenido, byte[] firma) {
        if (contenido.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (contenido[i] != firma[i]) {
                return false;
            }
        }
        return true;
    }

    private void verificarEvento(Long eventoId) {
        if (!eventoRepository.existsById(eventoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    /** Foto lista para enviar: bytes y tipo (image/jpeg o image/png). */
    public record FotoComentario(byte[] contenido, MediaType tipo) {
    }
}
