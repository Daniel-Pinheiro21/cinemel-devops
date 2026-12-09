package com.cinemel.usuario;

import io.swagger.v3.oas.annotations.media.Schema;

/** Dados públicos de um usuário. O hash da senha nunca é devolvido pela API. */
public record UsuarioResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Maria Souza") String nome,
        @Schema(example = "maria@email.com") String email,
        Papel papel) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPapel());
    }
}
