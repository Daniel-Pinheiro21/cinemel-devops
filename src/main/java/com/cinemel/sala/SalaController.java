package com.cinemel.sala;

import java.util.List;

import com.cinemel.compartilhado.Localizacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/salas")
@Tag(name = "Salas", description = "Salas de exibição. Consulta pública; alterações só para ADMIN.")
public class SalaController {

    private final SalaService salaService;

    public SalaController(SalaService salaService) {
        this.salaService = salaService;
    }

    @Operation(summary = "Cadastrar sala", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "201", description = "Sala cadastrada")
    @ApiResponse(responseCode = "400", description = "Campos inválidos", content = @Content)
    @PostMapping
    public ResponseEntity<Sala> criar(@Valid @RequestBody SalaRequest request) {
        Sala sala = salaService.criar(request);
        return ResponseEntity.created(Localizacao.doRecurso(sala.getId())).body(sala);
    }

    @Operation(summary = "Listar salas")
    @GetMapping
    public List<Sala> listar() {
        return salaService.listar();
    }

    @Operation(summary = "Consultar sala por ID")
    @ApiResponse(responseCode = "200", description = "Sala encontrada")
    @ApiResponse(responseCode = "404", description = "Sala não encontrada", content = @Content)
    @GetMapping("/{id}")
    public Sala buscarPorId(@PathVariable Long id) {
        return salaService.buscarPorId(id);
    }

    @Operation(summary = "Atualizar sala", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "200", description = "Sala atualizada")
    @ApiResponse(responseCode = "404", description = "Sala não encontrada", content = @Content)
    @PutMapping("/{id}")
    public Sala atualizar(@PathVariable Long id, @Valid @RequestBody SalaRequest request) {
        return salaService.atualizar(id, request);
    }

    @Operation(summary = "Excluir sala", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "204", description = "Sala excluída")
    @ApiResponse(responseCode = "404", description = "Sala não encontrada", content = @Content)
    @ApiResponse(responseCode = "409", description = "Sala possui assentos ou sessões", content = @Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        salaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
