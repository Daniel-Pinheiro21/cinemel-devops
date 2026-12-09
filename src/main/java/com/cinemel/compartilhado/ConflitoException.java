package com.cinemel.compartilhado;

/** Lançada quando a operação conflita com o estado atual dos dados (resposta HTTP 409). */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
