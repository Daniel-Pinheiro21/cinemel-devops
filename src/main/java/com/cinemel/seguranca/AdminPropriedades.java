package com.cinemel.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Dados do administrador criado na primeira inicialização (prefixo cinemel.admin). */
@ConfigurationProperties(prefix = "cinemel.admin")
public record AdminPropriedades(String nome, String email, String senha) {
}
