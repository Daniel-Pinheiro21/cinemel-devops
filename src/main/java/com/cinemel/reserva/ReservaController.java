package com.cinemel.reserva;

import java.util.List;
import java.util.UUID;

import com.cinemel.reserva.ReservaDtos.Comprovante;
import com.cinemel.reserva.ReservaDtos.Lugar;
import com.cinemel.reserva.ReservaDtos.Pedido;
import com.cinemel.reserva.ReservaDtos.ReservaGestao;
import com.cinemel.reserva.ReservaDtos.Situacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservas")
@Tag(name = "Reservas", description = "Reserva de lugares. Clientes logados reservam; a gestão (ADMIN) lista e cancela.")
class ReservaController {

    private final ReservaService reservaService;

    ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @PostMapping
    @Operation(summary = "Reservar um lugar com simulação de pagamento opcional",
            security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "201", description = "Reserva criada; devolve o comprovante")
    @ApiResponse(responseCode = "400", description = "Sessão ou assento não informado", content = @Content)
    @ApiResponse(responseCode = "401", description = "Sem login", content = @Content)
    @ApiResponse(responseCode = "404", description = "Sessão inexistente ou assento de outra sala", content = @Content)
    @ApiResponse(responseCode = "409", description = "Assento já reservado nesta sessão", content = @Content)
    ResponseEntity<Comprovante> reservar(@Valid @RequestBody Pedido pedido, Authentication autenticacao) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservaService.reservar(pedido, autenticacao.getName()));
    }

    @GetMapping("/minhas")
    @Operation(summary = "Listar as reservas do cliente logado", security = @SecurityRequirement(name = "bearer"))
    List<Comprovante> minhas(Authentication autenticacao) {
        return reservaService.listarDoCliente(autenticacao.getName());
    }

    @GetMapping
    @Operation(summary = "Listar todas as reservas (gestão)", security = @SecurityRequirement(name = "bearer"))
    List<ReservaGestao> listar() {
        return reservaService.listarTodas();
    }

    @DeleteMapping("/{sessaoId}/{assentoId}/{referencia}")
    @Operation(summary = "Cancelar uma reserva e liberar o assento na sessão (gestão)",
            security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "204", description = "Reserva cancelada")
    @ApiResponse(responseCode = "404", description = "Reserva ou sessão inexistente", content = @Content)
    ResponseEntity<Void> cancelar(@PathVariable Long sessaoId, @PathVariable Long assentoId,
            @Parameter(description = "Referência exibida na lista da gestão") @PathVariable UUID referencia) {
        reservaService.cancelar(sessaoId, assentoId, referencia);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{codigo}/status")
    @Operation(summary = "Verificar se um comprovante ainda corresponde a uma reserva")
    ResponseEntity<Situacao> consultarSituacao(@PathVariable UUID codigo) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Situacao(reservaService.estaAtiva(codigo)));
    }

    @GetMapping("/disponibilidade/{sessaoId}")
    @Operation(summary = "Consultar lugares disponíveis na sessão")
    @ApiResponse(responseCode = "200", description = "Mapa de lugares da sessão")
    @ApiResponse(responseCode = "404", description = "Sessão inexistente", content = @Content)
    List<Lugar> consultarDisponibilidade(@PathVariable Long sessaoId) {
        return reservaService.consultarDisponibilidade(sessaoId);
    }
}
