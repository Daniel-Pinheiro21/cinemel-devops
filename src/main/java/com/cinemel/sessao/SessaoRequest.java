package com.cinemel.sessao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Dados aceitos para cadastrar ou atualizar uma sessão. */
public record SessaoRequest(
        @NotNull(message = "Informe o filme da sessão.")
        @Schema(description = "Identificador do filme", example = "1") Long filmeId,

        @NotNull(message = "Informe a sala da sessão.")
        @Schema(description = "Identificador da sala", example = "1") Long salaId,

        @NotNull(message = "Informe a data e a hora da sessão.")
        @Schema(example = "2026-12-04T20:30:00") LocalDateTime dataHora,

        @NotNull(message = "Informe o formato (DOIS_D, TRES_D ou IMAX).") Formato formato,

        @NotNull(message = "Informe o áudio (DUBLADO ou LEGENDADO).") Audio audio,

        @NotNull(message = "Informe o preço da sessão.")
        @DecimalMin(value = "0.00", message = "O preço não pode ser negativo.")
        @Schema(example = "32.00") BigDecimal precoBase) {
}
