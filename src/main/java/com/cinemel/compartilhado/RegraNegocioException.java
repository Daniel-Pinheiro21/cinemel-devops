package com.cinemel.compartilhado;

/** Lançada quando os dados recebidos violam uma regra de negócio (resposta HTTP 400). */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
