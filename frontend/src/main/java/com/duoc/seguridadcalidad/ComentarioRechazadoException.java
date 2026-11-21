package com.duoc.seguridadcalidad;

/** El backend rechazó el comentario (datos inválidos). El mensaje se muestra al usuario. */
public class ComentarioRechazadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ComentarioRechazadoException(String mensaje) {
        super(mensaje);
    }
}
