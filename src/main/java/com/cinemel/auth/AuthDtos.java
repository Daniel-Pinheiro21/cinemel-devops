package com.cinemel.auth;

import java.time.Instant;

import com.cinemel.usuario.UsuarioResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contratos de entrada e saída da autenticação. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Informe o e-mail.") @Email(message = "Informe um e-mail válido.")
            @Schema(example = "admin@cinemel.com") String email,
            @NotBlank(message = "Informe a senha.") @Schema(example = "Admin@123") String senha) {
    }

    public record RegistroRequest(
            @NotBlank(message = "Informe o nome.") @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
            @Schema(example = "Maria Souza") String nome,
            @NotBlank(message = "Informe o e-mail.") @Email(message = "Informe um e-mail válido.")
            @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
            @Schema(example = "maria@email.com") String email,
            @NotBlank(message = "Informe a senha.")
            @Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres.")
            @Schema(example = "Senha@123") String senha) {
    }

    public record TokenResponse(
            @Schema(description = "Envie no cabeçalho Authorization: Bearer <token>") String token,
            @Schema(example = "Bearer") String tipo,
            Instant expiraEm,
            UsuarioResponse usuario) {
    }
}
