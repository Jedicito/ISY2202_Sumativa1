package com.duoc.seguridadcalidad.model;

import java.time.LocalDateTime;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * Crea entidades con datos ficticios para las pruebas unitarias.
 * Las entidades no tienen setters (sus datos solo vienen de la base de datos),
 * por eso los campos se asignan con ReflectionTestUtils.
 */
public final class EntidadesPrueba {

    private EntidadesPrueba() {
    }

    public static Usuario usuario(long id, String username, String rol) {
        Usuario u = new Usuario();
        ReflectionTestUtils.setField(u, "id", id);
        ReflectionTestUtils.setField(u, "username", username);
        ReflectionTestUtils.setField(u, "password", "$2a$10$hashFicticioQueNoEsUnaClaveReal");
        ReflectionTestUtils.setField(u, "rol", rol);
        return u;
    }

    public static Evento evento(long id, String nombre) {
        Evento e = new Evento();
        ReflectionTestUtils.setField(e, "id", id);
        ReflectionTestUtils.setField(e, "nombre", nombre);
        ReflectionTestUtils.setField(e, "categoria", "Torneo");
        ReflectionTestUtils.setField(e, "juego", "League of Legends");
        ReflectionTestUtils.setField(e, "ciudad", "Santiago");
        ReflectionTestUtils.setField(e, "direccion", "Av. Libertador Bernardo O'Higgins 1450");
        ReflectionTestUtils.setField(e, "fechaHora", LocalDateTime.of(2026, 12, 12, 15, 0));
        ReflectionTestUtils.setField(e, "descripcion", "Torneo abierto 5 vs 5.");
        ReflectionTestUtils.setField(e, "organizadores", "Club de Esports Santiago");
        ReflectionTestUtils.setField(e, "expositores", "Casters invitados");
        ReflectionTestUtils.setField(e, "estacionamiento", true);
        ReflectionTestUtils.setField(e, "locomocion", true);
        ReflectionTestUtils.setField(e, "comida", false);
        ReflectionTestUtils.setField(e, "alojamiento", false);
        ReflectionTestUtils.setField(e, "destacado", true);
        ReflectionTestUtils.setField(e, "imagen", "evento-1.jpg");
        return e;
    }

    public static Comentario comentario(long id, Usuario autor, int estrellas, String foto) {
        Comentario c = new Comentario(1L, autor, "Muy buena organización, ¡volvería!", estrellas, foto, null,
                LocalDateTime.of(2026, 11, 15, 18, 30));
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }
}
