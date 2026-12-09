package com.cinemel.compartilhado;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Fábrica de respostas de erro padronizadas (RFC 7807) com títulos em português. */
public final class Problemas {

    public static final String NAO_AUTENTICADO = "Faça login para acessar este recurso.";
    public static final String ACESSO_NEGADO = "Você não tem permissão para acessar este recurso.";

    private static final Map<HttpStatus, String> TITULOS = Map.of(
            HttpStatus.BAD_REQUEST, "Requisição inválida",
            HttpStatus.UNAUTHORIZED, "Não autenticado",
            HttpStatus.FORBIDDEN, "Acesso negado",
            HttpStatus.NOT_FOUND, "Recurso não encontrado",
            HttpStatus.CONFLICT, "Conflito",
            HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno");

    private Problemas() {
    }

    public static ProblemDetail criar(HttpStatus status, String mensagem) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, mensagem);
        problema.setTitle(TITULOS.getOrDefault(status, status.getReasonPhrase()));
        return problema;
    }

    /** JSON do problema para respostas escritas fora do Spring MVC (filtros de segurança). */
    public static String json(HttpStatus status, String mensagem, String caminho) {
        return "{\"type\":\"about:blank\",\"title\":\"" + escapar(TITULOS.getOrDefault(status, status.getReasonPhrase()))
                + "\",\"status\":" + status.value()
                + ",\"detail\":\"" + escapar(mensagem)
                + "\",\"instance\":\"" + escapar(caminho) + "\"}";
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
