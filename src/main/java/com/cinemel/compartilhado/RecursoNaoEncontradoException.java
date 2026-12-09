package com.cinemel.compartilhado;

/** Lançada quando um registro solicitado não existe (resposta HTTP 404). */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
