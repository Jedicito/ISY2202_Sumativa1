package com.duoc.seguridadcalidad.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.duoc.seguridadcalidad.model.Comentario;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    /** Comentarios de un evento, del más reciente al más antiguo, con su autor. */
    @EntityGraph(attributePaths = "usuario")
    List<Comentario> findByEventoIdOrderByFechaDesc(Long eventoId);

    boolean existsByEventoIdAndUsuarioUsername(Long eventoId, String username);
}
