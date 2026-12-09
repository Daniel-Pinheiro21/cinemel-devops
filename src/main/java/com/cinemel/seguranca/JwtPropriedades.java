package com.cinemel.seguranca;

import java.nio.charset.StandardCharsets;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração dos tokens JWT (prefixo cinemel.jwt).
 *
 * @param secret           segredo HS256, com pelo menos 32 bytes
 * @param expiracaoMinutos validade do token em minutos
 */
@ConfigurationProperties(prefix = "cinemel.jwt")
public record JwtPropriedades(String secret, long expiracaoMinutos) {

    public JwtPropriedades {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("cinemel.jwt.secret (JWT_SECRET) precisa ter pelo menos 32 caracteres.");
        }
        if (expiracaoMinutos <= 0) {
            expiracaoMinutos = 120;
        }
    }
}
