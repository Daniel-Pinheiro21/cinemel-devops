package com.cinemel.reserva;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Contratos de entrada e saída da API de reservas. */
public final class ReservaDtos {

    private ReservaDtos() {
    }

    public record Pedido(
            @NotNull(message = "Informe a sessão.") @Schema(example = "1") Long sessaoId,
            @NotNull(message = "Informe o assento.") @Schema(example = "1") Long assentoId,
            @Schema(description = "Opcional: simula o pagamento sem cobrança") PagamentoSimulado.Metodo metodoPagamento) {
    }

    public record Comprovante(UUID codigo, String filme, String sala, LocalDateTime dataHora,
            @Schema(example = "A1") String assento, PagamentoSimulado.Metodo metodoPagamento) {
    }

    public record Lugar(Long id, String fileira, int numero, boolean reservado) {
    }

    public record Situacao(boolean ativa) {
    }

    public record ReservaGestao(Long sessaoId, Long assentoId, String filme, String sala,
            LocalDateTime dataHora, String fileira, int numero, PagamentoSimulado.Metodo metodoPagamento,
            String cliente, UUID referencia) {
    }
}
