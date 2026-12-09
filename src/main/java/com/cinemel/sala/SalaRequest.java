package com.cinemel.sala;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados aceitos para cadastrar ou atualizar uma sala. */
public record SalaRequest(
        @NotBlank(message = "Informe o nome da sala.")
        @Size(max = 50, message = "O nome da sala deve ter no máximo 50 caracteres.")
        @Schema(example = "Sala 1") String nome,

        @Positive(message = "O total de fileiras deve ser maior que zero.")
        @Schema(example = "10") Integer totalFileiras,

        @Positive(message = "A quantidade de assentos por fileira deve ser maior que zero.")
        @Schema(example = "15") Integer assentosPorFileira) {

    void aplicarEm(Sala sala) {
        sala.setNome(nome.trim());
        sala.setTotalFileiras(totalFileiras);
        sala.setAssentosPorFileira(assentosPorFileira);
    }
}
