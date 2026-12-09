package com.cinemel.catalogo;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados aceitos para cadastrar ou atualizar um filme. */
public record FilmeRequest(
        @NotBlank(message = "Informe o título do filme.")
        @Size(max = 150, message = "O título deve ter no máximo 150 caracteres.")
        @Schema(example = "Homem-Aranha: Sem Volta pra Casa") String titulo,

        @Size(max = 2000, message = "A sinopse deve ter no máximo 2000 caracteres.")
        @Schema(example = "Peter Parker tem sua identidade revelada ao mundo.") String sinopse,

        @Positive(message = "A duração deve ser maior que zero.")
        @Schema(example = "148") Integer duracaoMinutos,

        @Size(max = 3, message = "A classificação deve ter no máximo 3 caracteres.")
        @Schema(example = "12") String classificacao,

        @Schema(example = "2026-09-10") LocalDate dataEstreia,

        @Size(max = 255, message = "A URL do pôster deve ter no máximo 255 caracteres.")
        @Schema(example = "https://image.tmdb.org/t/p/w500/exemplo.jpg") String posterUrl,

        @NotNull(message = "Informe a situação do filme (EM_CARTAZ ou EM_BREVE).") StatusFilme status) {

    void aplicarEm(Filme filme) {
        filme.setTitulo(titulo.trim());
        filme.setSinopse(sinopse);
        filme.setDuracaoMinutos(duracaoMinutos);
        filme.setClassificacao(classificacao);
        filme.setDataEstreia(dataEstreia);
        filme.setPosterUrl(posterUrl);
        filme.setStatus(status);
    }
}
