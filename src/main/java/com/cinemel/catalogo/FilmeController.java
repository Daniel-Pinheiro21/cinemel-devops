package com.cinemel.catalogo;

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
@RequestMapping("/filmes")
@Tag(name = "Filmes", description = "Catálogo de filmes. Consulta pública; cadastro, alteração e exclusão só para ADMIN.")
public class FilmeController {

    private final FilmeService filmeService;

    public FilmeController(FilmeService filmeService) {
        this.filmeService = filmeService;
    }

    @Operation(summary = "Cadastrar filme", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "201", description = "Filme cadastrado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos", content = @Content)
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Usuário não é ADMIN", content = @Content)
    @PostMapping
    public ResponseEntity<Filme> criar(@Valid @RequestBody FilmeRequest request) {
        Filme filme = filmeService.criar(request);
        return ResponseEntity.created(Localizacao.doRecurso(filme.getId())).body(filme);
    }

    @Operation(summary = "Listar filmes")
    @GetMapping
    public List<Filme> listar() {
        return filmeService.listar();
    }

    @Operation(summary = "Consultar filme por ID")
    @ApiResponse(responseCode = "200", description = "Filme encontrado")
    @ApiResponse(responseCode = "404", description = "Filme não encontrado", content = @Content)
    @GetMapping("/{id}")
    public Filme buscarPorId(@PathVariable Long id) {
        return filmeService.buscarPorId(id);
    }

    @Operation(summary = "Atualizar filme", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "200", description = "Filme atualizado")
    @ApiResponse(responseCode = "404", description = "Filme não encontrado", content = @Content)
    @PutMapping("/{id}")
    public Filme atualizar(@PathVariable Long id, @Valid @RequestBody FilmeRequest request) {
        return filmeService.atualizar(id, request);
    }

    @Operation(summary = "Excluir filme", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "204", description = "Filme excluído")
    @ApiResponse(responseCode = "404", description = "Filme não encontrado", content = @Content)
    @ApiResponse(responseCode = "409", description = "Filme possui sessões cadastradas", content = @Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        filmeService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
