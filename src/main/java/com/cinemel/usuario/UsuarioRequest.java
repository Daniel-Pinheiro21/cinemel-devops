package com.cinemel.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dados que o ADMIN informa para cadastrar ou atualizar um usuário. */
public record UsuarioRequest(
        @NotBlank(message = "Informe o nome.")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
        @Schema(example = "Maria Souza") String nome,

        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
        @Schema(example = "maria@email.com") String email,

        @Pattern(regexp = "^$|^.{6,72}$", message = "A senha deve ter entre 6 e 72 caracteres.")
        @Schema(description = "Obrigatória no cadastro. Na atualização, deixe vazia para manter a senha atual.",
                example = "Senha@123") String senha,

        @NotNull(message = "Informe o papel (ADMIN ou CLIENTE).") Papel papel) {
}
