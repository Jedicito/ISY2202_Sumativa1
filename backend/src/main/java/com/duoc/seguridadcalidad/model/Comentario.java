package com.duoc.seguridadcalidad.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Comentario de un usuario sobre un evento, con su valoración de 1 a 5 estrellas. */
@Entity
@Table(name = "comentario")
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false)
    private int estrellas;

    /** Nombre del archivo de la foto guardada por el backend (opcional). */
    @Column(length = 255)
    private String foto;

    /** Link de YouTube (opcional). */
    @Column(name = "video_url", length = 200)
    private String videoUrl;

    @Column(nullable = false)
    private LocalDateTime fecha;

    protected Comentario() {
    }

    public Comentario(Long eventoId, Usuario usuario, String texto, int estrellas,
                      String foto, String videoUrl, LocalDateTime fecha) {
        this.eventoId = eventoId;
        this.usuario = usuario;
        this.texto = texto;
        this.estrellas = estrellas;
        this.foto = foto;
        this.videoUrl = videoUrl;
        this.fecha = fecha;
    }

    public Long getId() {
        return id;
    }

    public Long getEventoId() {
        return eventoId;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getTexto() {
        return texto;
    }

    public int getEstrellas() {
        return estrellas;
    }

    public String getFoto() {
        return foto;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
