package com.duoc.seguridadcalidad.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.duoc.seguridadcalidad.DatosDePrueba;
import com.duoc.seguridadcalidad.model.Usuario;

/** Búsqueda de usuarios sobre la base H2 de pruebas. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DatosDePrueba
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @DisplayName("Encuentra al usuario por su nombre; la contraseña está guardada como hash BCrypt")
    void porNombre() {
        Usuario admin = usuarioRepository.findByUsername("admin").orElseThrow();

        assertThat(admin.getRol()).isEqualTo("ADMIN");
        assertThat(admin.getPassword()).startsWith("$2").hasSize(60);
    }

    @Test
    @DisplayName("Un nombre que no existe no devuelve nada")
    void inexistente() {
        assertThat(usuarioRepository.findByUsername("nadie")).isEmpty();
    }
}
