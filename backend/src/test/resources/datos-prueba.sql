-- Datos FICTICIOS para las pruebas del backend (base H2 en memoria).
-- No son los datos ni las contraseñas reales de la aplicación.
--
-- Los 3 usuarios tienen la contraseña de prueba "Clave-Prueba-2026"
-- (hash BCrypt). Solo existe en esta base de pruebas.
-- Se carga antes de cada prueba que lo indica con @Sql: deja siempre los
-- mismos datos de partida.

DELETE FROM comentario;
DELETE FROM evento;
DELETE FROM usuario;

INSERT INTO usuario (id, username, password, rol) VALUES
  (1, 'admin',    '$2b$04$DYLDw1FKUCtackzdwVUvl.2tJ/kSQwZtoAFxnOXoaP8MuisxN3alK', 'ADMIN'),
  (2, 'jugador1', '$2b$04$LFH1gRW8czz/72LxQ7Wjpepien.0/9j2wuNK7qAm7sKyOKgZb80Hq', 'USER'),
  (3, 'jugador2', '$2b$04$NwcE6Mp4/0Ah5gjDmSzzYubWX7FsYGye9w84M3D.fYqRt02KSRzFW', 'USER');

INSERT INTO evento (id, nombre, categoria, juego, ciudad, direccion, fecha_hora,
                    descripcion, organizadores, expositores,
                    estacionamiento, locomocion, comida, alojamiento, destacado, imagen) VALUES
  (1, 'Copa Pixel Santiago', 'Torneo', 'League of Legends', 'Santiago',
   'Av. Libertador Bernardo O''Higgins 1450, Santiago Centro', '2026-12-12 15:00:00',
   'Torneo abierto 5 vs 5 con premios para los tres primeros lugares.',
   'Club de Esports Santiago', 'Casters invitados',
   TRUE, TRUE, TRUE, FALSE, TRUE, 'evento-1.jpg'),
  (2, 'Retro Fest Valparaíso', 'Convención', 'Juegos retro', 'Valparaíso',
   'Calle Blanco 980, Valparaíso', '2027-01-16 11:00:00',
   'Convención de consolas y juegos clásicos.',
   'Asociación Retro Gamers del Puerto', 'Coleccionistas invitados',
   FALSE, TRUE, TRUE, TRUE, FALSE, 'evento-2.jpg'),
  (3, 'LAN Party Sur', 'LAN Party', 'Counter-Strike 2', 'Concepción',
   'Av. Pedro de Valdivia 1200, Concepción', '2027-02-06 10:00:00',
   'Jornada de 24 horas de juego en red local.',
   'Colectivo LAN Biobío', 'Charla de armado de PC',
   TRUE, FALSE, TRUE, FALSE, TRUE, 'evento-3.jpg');

-- Evento 1: comentarios de jugador2 (5 estrellas) y admin (4 estrellas).
-- jugador1 todavía no comenta el evento 1.
INSERT INTO comentario (evento_id, usuario_id, texto, estrellas, foto, video_url, fecha) VALUES
  (1, 3, 'Muy buena organización, ¡la final se vio increíble!', 5, NULL, NULL, '2026-11-15 18:30:00'),
  (1, 1, 'Buen ambiente; faltó señalética en la entrada.', 4, NULL, NULL, '2026-11-16 10:00:00');
