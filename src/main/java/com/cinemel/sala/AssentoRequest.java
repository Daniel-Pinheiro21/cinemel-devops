package com.cinemel.sala;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados aceitos para cadastrar ou atualizar um assento. */
public record AssentoRequest(
        @NotNull(message = "Informe a sala do assento.")
        @Schema(description = "Identificador da sala", example = "1") Long salaId,

        @NotBlank(message = "Informe a fileira.")
        @Size(max = 2, message = "A fileira deve ter no máximo 2 caracteres.")
        @Schema(example = "A") String fileira,

        @NotNull(message = "Informe o número do assento.")
        @Positive(message = "O número do assento deve ser maior que zero.")
        @Schema(example = "1") Integer numero,

        @NotNull(message = "Informe o tipo do assento.") TipoAssento tipo) {
}
