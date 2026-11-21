package com.duoc.seguridadcalidad.service;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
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
    private static final Set<String> EXTENSIONES_FOTO = Set.of("jpg", "jpeg", "png");

    /** Solo links de video de YouTube: https://www.youtube.com/watch?v=ID o https://youtu.be/ID */
    private static final Pattern VIDEO_YOUTUBE = Pattern.compile(
            "^https://(www\\.)?(youtube\\.com/watch\\?v=|youtu\\.be/)[A-Za-z0-9_-]{11}$");

    private final ComentarioRepository comentarioRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final JdbcTemplate jdbcTemplate;
    private final File directorioFotos;

    public ComentarioService(ComentarioRepository comentarioRepository,
                             EventoRepository eventoRepository,
                             UsuarioRepository usuarioRepository,
                             JdbcTemplate jdbcTemplate,
                             @Value("${app.fotos.directorio}") String directorioFotos) {
        this.comentarioRepository = comentarioRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.directorioFotos = new File(directorioFotos).getAbsoluteFile();
        try {
            Files.createDirectories(this.directorioFotos.toPath());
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

        // [v4] El INSERT se arma concatenando los datos del usuario dentro del SQL:
        // vulnerable a inyección SQL (OWASP A03). Se corrige después del análisis.
        String sql = "INSERT INTO comentario (evento_id, usuario_id, texto, estrellas, foto, video_url, fecha) VALUES ("
                + eventoId + ", " + usuario.getId() + ", '" + textoLimpio + "', " + estrellas + ", "
                + (nombreFoto == null ? "NULL" : "'" + nombreFoto + "'") + ", "
                + (video == null ? "NULL" : "'" + video + "'") + ", NOW())";
        try {
            jdbcTemplate.update(sql);
        } catch (DataIntegrityViolationException e) {
            throw new SolicitudInvalidaException("Ya publicaste tu comentario en este evento.");
        }
    }

    /** Contenido y tipo de la foto de un comentario. */
    public FotoComentario obtenerFoto(Long comentarioId) {
        Comentario comentario = comentarioRepository.findById(comentarioId)
                .filter(c -> c.getFoto() != null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        File archivo = new File(directorioFotos, comentario.getFoto());
        try {
            byte[] contenido = Files.readAllBytes(archivo.toPath());
            MediaType tipo = "png".equals(extension(comentario.getFoto())) ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return new FotoComentario(contenido, tipo);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    /** Guarda la foto (opcional) y devuelve el nombre con que quedó guardada. */
    private String guardarFoto(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            return null;
        }
        if (foto.getSize() > TAMANO_MAXIMO_FOTO) {
            throw new SolicitudInvalidaException("La foto puede pesar como máximo 2 MB.");
        }
        String nombre = foto.getOriginalFilename();
        if (!StringUtils.hasText(nombre) || !EXTENSIONES_FOTO.contains(extension(nombre))) {
            throw new SolicitudInvalidaException("La foto debe ser JPG o PNG.");
        }
        // [v4] Se usa el nombre original que envía el usuario para guardar el archivo:
        // vulnerable a path traversal (ej. "../../archivo.png"). Se corrige después del análisis.
        File destino = new File(directorioFotos, nombre);
        try {
            foto.transferTo(destino);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto", e);
        }
        return nombre;
    }

    private void verificarEvento(Long eventoId) {
        if (!eventoRepository.existsById(eventoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private static String extension(String nombre) {
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    /** Foto lista para enviar: bytes y tipo (image/jpeg o image/png). */
    public record FotoComentario(byte[] contenido, MediaType tipo) {
    }
}
