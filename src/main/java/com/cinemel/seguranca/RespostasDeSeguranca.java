package com.cinemel.seguranca;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.cinemel.compartilhado.Problemas;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Respostas 401 e 403 no mesmo formato de erro (RFC 7807) usado pelo resto da API. */
@Component
class RespostasDeSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String TOKEN_INVALIDO = "Token inválido ou expirado. Faça login novamente.";

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException erro) throws IOException {
        boolean enviouToken = request.getHeader(HttpHeaders.AUTHORIZATION) != null;
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        escrever(response, request, HttpStatus.UNAUTHORIZED,
                enviouToken ? TOKEN_INVALIDO : Problemas.NAO_AUTENTICADO);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException erro) throws IOException {
        escrever(response, request, HttpStatus.FORBIDDEN, Problemas.ACESSO_NEGADO);
    }

    private void escrever(HttpServletResponse response, HttpServletRequest request,
            HttpStatus status, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(Problemas.json(status, mensagem, request.getRequestURI()));
    }
}
