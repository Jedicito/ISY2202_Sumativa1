package com.duoc.seguridadcalidad.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.duoc.seguridadcalidad.model.EntidadesPrueba;
import com.duoc.seguridadcalidad.model.Usuario;
import com.duoc.seguridadcalidad.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsService servicio;

    @Test
    @DisplayName("Carga el usuario con su hash BCrypt y su rol como ROLE_*")
    void usuarioExistente() {
        Usuario admin = EntidadesPrueba.usuario(1, "admin", "ADMIN");
        when(usuarioRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        UserDetails detalles = servicio.loadUserByUsername("admin");

        assertThat(detalles.getUsername()).isEqualTo("admin");
        assertThat(detalles.getPassword()).isEqualTo(admin.getPassword());
        assertThat(detalles.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Usuario inexistente: error genérico que no repite el nombre buscado")
    void usuarioInexistente() {
        when(usuarioRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.loadUserByUsername("fantasma"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Usuario no encontrado");
    }
}
