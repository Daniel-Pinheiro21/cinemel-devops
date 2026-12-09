package com.cinemel.sessao;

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
@RequestMapping("/sessoes")
@Tag(name = "Sessões", description = "Programação de sessões. Consulta pública; alterações só para ADMIN.")
public class SessaoController {

    private final SessaoService sessaoService;

    public SessaoController(SessaoService sessaoService) {
        this.sessaoService = sessaoService;
    }

    @Operation(summary = "Cadastrar sessão", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "201", description = "Sessão cadastrada")
    @ApiResponse(responseCode = "400", description = "Campos inválidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Filme ou sala não encontrado. Confira filmeId e salaId.",
            content = @Content)
    @PostMapping
    public ResponseEntity<Sessao> criar(@Valid @RequestBody SessaoRequest request) {
        Sessao sessao = sessaoService.criar(request);
        return ResponseEntity.created(Localizacao.doRecurso(sessao.getId())).body(sessao);
    }

    @Operation(summary = "Listar sessões")
    @GetMapping
    public List<Sessao> listar() {
        return sessaoService.listar();
    }

    @Operation(summary = "Consultar sessão por ID")
    @ApiResponse(responseCode = "200", description = "Sessão encontrada")
    @ApiResponse(responseCode = "404", description = "Sessão não encontrada", content = @Content)
    @GetMapping("/{id}")
    public Sessao buscarPorId(@PathVariable Long id) {
        return sessaoService.buscarPorId(id);
    }

    @Operation(summary = "Atualizar sessão", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "200", description = "Sessão atualizada")
    @ApiResponse(responseCode = "404", description = "Sessão, filme ou sala não encontrado", content = @Content)
    @ApiResponse(responseCode = "409", description = "Sessão tem reservas", content = @Content)
    @PutMapping("/{id}")
    public Sessao atualizar(@PathVariable Long id, @Valid @RequestBody SessaoRequest request) {
        return sessaoService.atualizar(id, request);
    }

    @Operation(summary = "Excluir sessão", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "204", description = "Sessão excluída", content = @Content)
    @ApiResponse(responseCode = "404", description = "Sessão não encontrada", content = @Content)
    @ApiResponse(responseCode = "409", description = "Sessão tem reservas", content = @Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        sessaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
