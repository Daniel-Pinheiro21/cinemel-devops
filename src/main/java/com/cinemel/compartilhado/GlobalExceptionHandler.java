package com.cinemel.compartilhado;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte qualquer erro da API em uma resposta padronizada no formato RFC 7807
 * (application/problem+json), com mensagens em português e sem expor detalhes internos.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Restrições únicas do banco e a mensagem amigável de cada uma. */
    private static final Map<String, String> RESTRICOES = Map.of(
            "uk_assento_sala_fileira_numero", "Já existe um assento com essa fileira e número na sala selecionada.",
            "uk_reserva_sessao_assento", "Esse assento já foi reservado para esta sessão.",
            "uk_usuario_email", "Já existe um usuário cadastrado com esse e-mail.");

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail tratarNaoEncontrado(RecursoNaoEncontradoException erro) {
        return Problemas.criar(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail tratarConflito(ConflitoException erro) {
        return Problemas.criar(HttpStatus.CONFLICT, erro.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    ProblemDetail tratarRegraDeNegocio(RegraNegocioException erro) {
        return Problemas.criar(HttpStatus.BAD_REQUEST, erro.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail tratarAutenticacao(AuthenticationException erro) {
        return Problemas.criar(HttpStatus.UNAUTHORIZED, erro.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail tratarAcessoNegado(AccessDeniedException erro) {
        return Problemas.criar(HttpStatus.FORBIDDEN, Problemas.ACESSO_NEGADO);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail tratarParametroInvalido(MethodArgumentTypeMismatchException erro) {
        return Problemas.criar(HttpStatus.BAD_REQUEST,
                "O valor informado em '" + erro.getName() + "' não é válido.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail tratarIntegridade(DataIntegrityViolationException erro) {
        String mensagem = mensagemDaRestricao(erro);
        return Problemas.criar(HttpStatus.CONFLICT, mensagem != null ? mensagem
                : "A operação não pode ser concluída porque o registro está vinculado a outros dados.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail tratarErroInesperado(Exception erro) {
        LOG.error("Erro inesperado ao processar a requisição", erro);
        return Problemas.criar(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro inesperado. Tente novamente em instantes.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        erro.getBindingResult().getFieldErrors()
                .forEach(campo -> campos.putIfAbsent(campo.getField(), campo.getDefaultMessage()));
        ProblemDetail problema = Problemas.criar(HttpStatus.BAD_REQUEST, "Há campos inválidos na requisição.");
        problema.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(Problemas.criar(HttpStatus.BAD_REQUEST,
                "O corpo da requisição está vazio ou mal formatado."));
    }

    private String mensagemDaRestricao(DataIntegrityViolationException erro) {
        if (!(erro.getCause() instanceof ConstraintViolationException violacao)) {
            return null;
        }
        String nome = violacao.getConstraintName();
        if (nome == null) {
            // O H2 pode informar o nome da restrição apenas na mensagem do driver.
            nome = violacao.getSQLException().getMessage();
        }
        String texto = nome.toLowerCase(Locale.ROOT);
        return RESTRICOES.entrySet().stream()
                .filter(restricao -> texto.contains(restricao.getKey()))
                .map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }
}
