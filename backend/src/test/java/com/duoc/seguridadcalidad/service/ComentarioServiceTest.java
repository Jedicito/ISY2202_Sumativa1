package com.duoc.seguridadcalidad.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.duoc.seguridadcalidad.dto.ComentariosEvento;
import com.duoc.seguridadcalidad.model.Comentario;
import com.duoc.seguridadcalidad.model.EntidadesPrueba;
import com.duoc.seguridadcalidad.model.Usuario;
import com.duoc.seguridadcalidad.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.repository.EventoRepository;
import com.duoc.seguridadcalidad.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.service.ComentarioService.FotoComentario;

/**
 * Reglas de los comentarios, valoraciones y fotos. Los repositorios se
 * reemplazan por mocks y las fotos se guardan en una carpeta temporal.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ComentarioServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
    private static final String NOMBRE_PNG = "0f8fad5b-d9cb-469f-a165-70867728950e.png";
    private static final String NOMBRE_JPG = "7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg";

    @Mock
    private ComentarioRepository comentarioRepository;
    @Mock
    private EventoRepository eventoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @TempDir
    Path carpeta;

    private ComentarioService servicio;
    private final Usuario jugador1 = EntidadesPrueba.usuario(2, "jugador1", "USER");

    @BeforeEach
    void setUp() {
        servicio = new ComentarioService(comentarioRepository, eventoRepository, usuarioRepository, carpeta.toString());
        lenient().when(eventoRepository.existsById(1L)).thenReturn(true);
        lenient().when(usuarioRepository.findByUsername("jugador1")).thenReturn(Optional.of(jugador1));
    }

    private void publicar(String texto, int estrellas) {
        servicio.publicar(1L, "jugador1", texto, estrellas, null, null);
    }

    private Comentario guardado() {
        ArgumentCaptor<Comentario> captor = ArgumentCaptor.forClass(Comentario.class);
        verify(comentarioRepository).save(captor.capture());
        return captor.getValue();
    }

    private static void rechaza(Runnable accion, String mensaje) {
        assertThatThrownBy(accion::run).isInstanceOf(SolicitudInvalidaException.class).hasMessage(mensaje);
    }

    private static void responde(Runnable accion, HttpStatus estado) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(estado));
    }

    private long archivosGuardados() throws IOException {
        try (Stream<Path> archivos = Files.list(carpeta)) {
            return archivos.count();
        }
    }

    // ------------------------------------------------------------------ carpeta de fotos

    @Test
    @DisplayName("Crea la carpeta de fotos al iniciar si no existe")
    void creaCarpeta() {
        Path nueva = carpeta.resolve("fotos").resolve("comentarios");

        new ComentarioService(comentarioRepository, eventoRepository, usuarioRepository, nueva.toString());

        assertThat(nueva).isDirectory();
    }

    @Test
    @DisplayName("Si la carpeta de fotos no se puede crear, la aplicación no arranca con un error claro")
    void carpetaImposible() throws IOException {
        Path archivo = Files.createFile(carpeta.resolve("soy-un-archivo"));

        assertThatThrownBy(() -> new ComentarioService(comentarioRepository, eventoRepository, usuarioRepository,
                archivo.resolve("fotos").toString()))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessage("No se pudo crear la carpeta de fotos");
    }

    // ------------------------------------------------------------------ listar

    @Nested
    @DisplayName("Listar comentarios")
    class Listar {

        @Test
        @DisplayName("Calcula el promedio de estrellas con un decimal")
        void promedio() {
            Usuario jugador2 = EntidadesPrueba.usuario(3, "jugador2", "USER");
            Usuario admin = EntidadesPrueba.usuario(1, "admin", "ADMIN");
            when(comentarioRepository.findByEventoIdOrderByFechaDesc(1L)).thenReturn(List.of(
                    EntidadesPrueba.comentario(1, jugador2, 5, null),
                    EntidadesPrueba.comentario(2, admin, 4, null),
                    EntidadesPrueba.comentario(3, jugador1, 4, null)));

            ComentariosEvento resultado = servicio.listar(1L);

            assertThat(resultado.total()).isEqualTo(3);
            assertThat(resultado.promedio()).isEqualTo(4.3);
            assertThat(resultado.comentarios()).extracting(c -> c.autor()).containsExactly("jugador2", "admin", "jugador1");
        }

        @Test
        @DisplayName("Sin comentarios no hay promedio (no se muestra un 0 engañoso)")
        void sinComentarios() {
            when(comentarioRepository.findByEventoIdOrderByFechaDesc(1L)).thenReturn(List.of());

            ComentariosEvento resultado = servicio.listar(1L);

            assertThat(resultado.total()).isZero();
            assertThat(resultado.promedio()).isNull();
        }

        @Test
        @DisplayName("Evento inexistente: 404")
        void eventoInexistente() {
            responde(() -> servicio.listar(99L), HttpStatus.NOT_FOUND);
        }
    }

    // ------------------------------------------------------------------ publicar: validaciones

    @Nested
    @DisplayName("Publicar: validación del texto")
    class Texto {

        @Test
        @DisplayName("Texto vacío, nulo o solo espacios: se rechaza")
        void vacio() {
            rechaza(() -> publicar(null, 4), "Escribe un comentario.");
            rechaza(() -> publicar("", 4), "Escribe un comentario.");
            rechaza(() -> publicar("    ", 4), "Escribe un comentario.");
            verify(comentarioRepository, never()).save(any());
        }

        @Test
        @DisplayName("Más de 500 caracteres: se rechaza")
        void muyLargo() {
            rechaza(() -> publicar("a".repeat(501), 4), "El comentario puede tener como máximo 500 caracteres.");
        }

        @Test
        @DisplayName("Exactamente 500 caracteres: se acepta (límite incluido)")
        void limiteExacto() {
            publicar("a".repeat(500), 4);

            assertThat(guardado().getTexto()).hasSize(500);
        }

        @Test
        @DisplayName("Textos en español con tildes, ñ, apóstrofos y signos se guardan igual, sin espacios sobrantes")
        void textoDiverso() {
            publicar("  ¡Excelente! La final en Ñuñoa estuvo increíble; nos vemos en O'Higgins.  ", 5);

            assertThat(guardado().getTexto())
                    .isEqualTo("¡Excelente! La final en Ñuñoa estuvo increíble; nos vemos en O'Higgins.");
        }

        @Test
        @DisplayName("Un texto con forma de inyección SQL se guarda como texto común (va como parámetro)")
        void textoConFormaDeInyeccion() {
            publicar("ok', 5); DELETE FROM comentario; --", 3);

            assertThat(guardado().getTexto()).isEqualTo("ok', 5); DELETE FROM comentario; --");
        }
    }

    @Nested
    @DisplayName("Publicar: validación de las estrellas")
    class Estrellas {

        @ParameterizedTest(name = "{0} estrellas: se rechaza")
        @ValueSource(ints = {-1, 0, 6, 100})
        void fueraDeRango(int estrellas) {
            rechaza(() -> publicar("texto", estrellas), "La valoración debe ser de 1 a 5 estrellas.");
        }

        @ParameterizedTest(name = "{0} estrellas: se acepta")
        @ValueSource(ints = {1, 2, 3, 4, 5})
        void dentroDeRango(int estrellas) {
            publicar("texto", estrellas);

            assertThat(guardado().getEstrellas()).isEqualTo(estrellas);
        }
    }

    @Nested
    @DisplayName("Publicar: validación del link de video")
    class Video {

        @ParameterizedTest(name = "{0}: se acepta")
        @ValueSource(strings = {"https://www.youtube.com/watch?v=abcdefghijk", "https://youtube.com/watch?v=A1b2C3d4E5_",
                "https://youtu.be/abc-defghij", "  https://youtu.be/abcdefghijk  "})
        void linksValidos(String link) {
            servicio.publicar(1L, "jugador1", "texto", 4, link, null);

            assertThat(guardado().getVideoUrl()).isEqualTo(link.trim());
        }

        @ParameterizedTest(name = "{0}: se rechaza")
        @ValueSource(strings = {"http://www.youtube.com/watch?v=abcdefghijk", "https://sitio-falso.com/watch?v=abcdefghijk",
                "https://youtu.be/abc", "https://youtu.be/abcdefghijk?x=<script>", "javascript:alert(1)"})
        void linksInvalidos(String link) {
            rechaza(() -> servicio.publicar(1L, "jugador1", "texto", 4, link, null),
                    "El video debe ser un link de YouTube: https://www.youtube.com/watch?v=... o https://youtu.be/...");
        }

        @Test
        @DisplayName("Sin video (vacío o espacios): se guarda sin link")
        void sinVideo() {
            servicio.publicar(1L, "jugador1", "texto", 4, "   ", null);

            assertThat(guardado().getVideoUrl()).isNull();
        }
    }

    @Nested
    @DisplayName("Publicar: evento, autor y duplicados")
    class EventoYAutor {

        @Test
        @DisplayName("Comentario válido: se guarda con el usuario del token como autor")
        void autorDelToken() {
            publicar("Muy buen evento", 4);

            Comentario c = guardado();
            assertThat(c.getUsuario()).isSameAs(jugador1);
            assertThat(c.getEventoId()).isEqualTo(1L);
            assertThat(c.getFoto()).isNull();
            assertThat(c.getFecha()).isNotNull();
        }

        @Test
        @DisplayName("Evento inexistente: 404")
        void eventoInexistente() {
            responde(() -> servicio.publicar(99L, "jugador1", "texto", 4, null, null), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Usuario del token que ya no existe: 401")
        void usuarioInexistente() {
            when(usuarioRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

            responde(() -> servicio.publicar(1L, "fantasma", "texto", 4, null, null), HttpStatus.UNAUTHORIZED);
        }

        @Test
        @DisplayName("Un usuario solo puede comentar una vez cada evento")
        void duplicado() {
            when(comentarioRepository.existsByEventoIdAndUsuarioUsername(1L, "jugador1")).thenReturn(true);

            rechaza(() -> publicar("otra vez", 5), "Ya publicaste tu comentario en este evento.");
            verify(comentarioRepository, never()).save(any());
        }

        @Test
        @DisplayName("Duplicado detectado por la base de datos (dos envíos simultáneos): se rechaza y se borra la foto")
        void duplicadoEnBaseDeDatos() throws IOException {
            when(comentarioRepository.save(any())).thenThrow(new DataIntegrityViolationException("uk_comentario"));
            MockMultipartFile foto = new MockMultipartFile("foto", "foto.png", "image/png", PNG);

            rechaza(() -> servicio.publicar(1L, "jugador1", "texto", 4, null, foto),
                    "Ya publicaste tu comentario en este evento.");
            assertThat(archivosGuardados()).isZero();
        }

        @Test
        @DisplayName("Duplicado detectado por la base de datos sin foto: se rechaza igual")
        void duplicadoEnBaseDeDatosSinFoto() {
            when(comentarioRepository.save(any())).thenThrow(new DataIntegrityViolationException("uk_comentario"));

            rechaza(() -> publicar("texto", 4), "Ya publicaste tu comentario en este evento.");
        }
    }

    // ------------------------------------------------------------------ publicar: fotos

    @Nested
    @DisplayName("Publicar: fotos")
    class Fotos {

        @Test
        @DisplayName("PNG real: se guarda con un nombre aleatorio generado por el backend")
        void png() throws IOException {
            servicio.publicar(1L, "jugador1", "texto", 4, null,
                    new MockMultipartFile("foto", "vacaciones.png", "image/png", PNG));

            String nombre = guardado().getFoto();
            assertThat(nombre).matches("[0-9a-f-]{36}\\.png");
            assertThat(Files.readAllBytes(carpeta.resolve(nombre))).isEqualTo(PNG);
        }

        @Test
        @DisplayName("JPG real: se guarda con extensión .jpg, aunque el archivo diga otra cosa")
        void jpg() {
            servicio.publicar(1L, "jugador1", "texto", 4, null,
                    new MockMultipartFile("foto", "foto.png", "image/png", JPG));

            assertThat(guardado().getFoto()).endsWith(".jpg");
        }

        @Test
        @DisplayName("Un HTML renombrado como .png se rechaza: se revisa el contenido, no la extensión")
        void htmlDisfrazado() throws IOException {
            MockMultipartFile falsa = new MockMultipartFile("foto", "foto.png", "image/png",
                    "<html><script>alert(1)</script></html>".getBytes());

            rechaza(() -> servicio.publicar(1L, "jugador1", "texto", 4, null, falsa), "La foto debe ser JPG o PNG.");
            assertThat(archivosGuardados()).isZero();
        }

        @Test
        @DisplayName("Archivo más corto que una firma de imagen: se rechaza")
        void archivoDiminuto() {
            MockMultipartFile diminuta = new MockMultipartFile("foto", "x.jpg", "image/jpeg", new byte[] {(byte) 0xFF});

            rechaza(() -> servicio.publicar(1L, "jugador1", "texto", 4, null, diminuta), "La foto debe ser JPG o PNG.");
        }

        @Test
        @DisplayName("Path traversal: un nombre como ../../ no se usa; la foto queda dentro de la carpeta")
        void nombreMalicioso() throws IOException {
            servicio.publicar(1L, "jugador1", "texto", 4, null,
                    new MockMultipartFile("foto", "../../config/application.properties", "image/png", PNG));

            assertThat(guardado().getFoto()).doesNotContain("..").doesNotContain("application");
            assertThat(archivosGuardados()).isEqualTo(1);
        }

        @Test
        @DisplayName("Foto de más de 2 MB: se rechaza")
        void muyGrande() {
            byte[] grande = new byte[2 * 1024 * 1024 + 1];
            System.arraycopy(PNG, 0, grande, 0, PNG.length);

            rechaza(() -> servicio.publicar(1L, "jugador1", "texto", 4, null,
                    new MockMultipartFile("foto", "grande.png", "image/png", grande)), "La foto puede pesar como máximo 2 MB.");
        }

        @Test
        @DisplayName("Foto vacía: el comentario se guarda sin foto")
        void vacia() {
            servicio.publicar(1L, "jugador1", "texto", 4, null,
                    new MockMultipartFile("foto", "", "application/octet-stream", new byte[0]));

            assertThat(guardado().getFoto()).isNull();
        }

        @Test
        @DisplayName("Si la foto no se puede leer, se informa el error y no se guarda el comentario")
        void ilegible() throws IOException {
            MultipartFile foto = mock(MultipartFile.class);
            when(foto.isEmpty()).thenReturn(false);
            when(foto.getSize()).thenReturn(10L);
            when(foto.getBytes()).thenThrow(new IOException("disco"));

            assertThatThrownBy(() -> servicio.publicar(1L, "jugador1", "texto", 4, null, foto))
                    .isInstanceOf(UncheckedIOException.class);
            verify(comentarioRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------------------ obtener foto

    @Nested
    @DisplayName("Obtener la foto de un comentario")
    class ObtenerFoto {

        private void comentarioConFoto(long id, String nombre) {
            when(comentarioRepository.findById(id))
                    .thenReturn(Optional.of(EntidadesPrueba.comentario(id, jugador1, 4, nombre)));
        }

        @Test
        @DisplayName("PNG guardado: se entrega con tipo image/png")
        void png() throws IOException {
            Files.write(carpeta.resolve(NOMBRE_PNG), PNG);
            comentarioConFoto(1, NOMBRE_PNG);

            FotoComentario foto = servicio.obtenerFoto(1L);

            assertThat(foto.contenido()).isEqualTo(PNG);
            assertThat(foto.tipo()).isEqualTo(MediaType.IMAGE_PNG);
        }

        @Test
        @DisplayName("JPG guardado: se entrega con tipo image/jpeg")
        void jpg() throws IOException {
            Files.write(carpeta.resolve(NOMBRE_JPG), JPG);
            comentarioConFoto(2, NOMBRE_JPG);

            assertThat(servicio.obtenerFoto(2L).tipo()).isEqualTo(MediaType.IMAGE_JPEG);
        }

        @Test
        @DisplayName("Comentario inexistente: 404")
        void comentarioInexistente() {
            when(comentarioRepository.findById(99L)).thenReturn(Optional.empty());

            responde(() -> servicio.obtenerFoto(99L), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Comentario sin foto: 404")
        void sinFoto() {
            comentarioConFoto(3, null);

            responde(() -> servicio.obtenerFoto(3L), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Path traversal: un nombre de foto manipulado en la base de datos no sale de la carpeta (404)")
        void nombreManipulado() {
            comentarioConFoto(4, "../../config/application.properties");

            responde(() -> servicio.obtenerFoto(4L), HttpStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("Archivo borrado del disco: 404, sin mostrar errores internos")
        void archivoBorrado() {
            comentarioConFoto(5, NOMBRE_PNG);

            responde(() -> servicio.obtenerFoto(5L), HttpStatus.NOT_FOUND);
        }
    }
}
