package com.cinemel.sala;

import java.util.List;

import com.cinemel.compartilhado.Localizacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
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
@RequestMapping("/assentos")
@Tag(name = "Assentos", description = "Assentos de cada sala. Consulta pública; alterações só para ADMIN.")
public class AssentoController {

    private final AssentoService assentoService;

    public AssentoController(AssentoService assentoService) {
        this.assentoService = assentoService;
    }

    @Operation(summary = "Cadastrar assento", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "201", description = "Assento cadastrado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Sala inexistente", content = @Content)
    @ApiResponse(responseCode = "409", description = "Já existe um assento nessa sala, fileira e número",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<Assento> criar(@Valid @RequestBody AssentoRequest request) {
        Assento assento = assentoService.criar(request);
        return ResponseEntity.created(Localizacao.doRecurso(assento.getId())).body(assento);
    }

    @Operation(summary = "Listar assentos")
    @GetMapping
    public List<Assento> listar() {
        return assentoService.listar();
    }

    @Operation(summary = "Consultar assento por ID")
    @ApiResponse(responseCode = "200", description = "Assento encontrado")
    @ApiResponse(responseCode = "404", description = "Assento não encontrado", content = @Content)
    @GetMapping("/{id}")
    public Assento buscarPorId(@PathVariable Long id) {
        return assentoService.buscarPorId(id);
    }

    @Operation(summary = "Atualizar assento", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "200", description = "Assento atualizado")
    @ApiResponse(responseCode = "404", description = "Assento ou sala não encontrado", content = @Content)
    @ApiResponse(responseCode = "409", description = "Assento tem reservas ou duplicaria outro", content = @Content)
    @PutMapping("/{id}")
    public Assento atualizar(@PathVariable Long id, @Valid @RequestBody AssentoRequest request) {
        return assentoService.atualizar(id, request);
    }

    @Operation(summary = "Excluir assento", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "204", description = "Assento excluído")
    @ApiResponse(responseCode = "404", description = "Assento não encontrado", content = @Content)
    @ApiResponse(responseCode = "409", description = "Assento tem reservas", content = @Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        assentoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
