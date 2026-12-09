package com.cinemel.catalogo;

import java.util.List;

import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio do catálogo de filmes. */
@Service
public class FilmeService {

    private final FilmeRepository filmeRepository;

    public FilmeService(FilmeRepository filmeRepository) {
        this.filmeRepository = filmeRepository;
    }

    @Transactional
    public Filme criar(FilmeRequest request) {
        Filme filme = new Filme();
        request.aplicarEm(filme);
        return filmeRepository.save(filme);
    }

    @Transactional(readOnly = true)
    public List<Filme> listar() {
        return filmeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Filme buscarPorId(Long id) {
        return filmeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Filme não encontrado."));
    }

    @Transactional
    public Filme atualizar(Long id, FilmeRequest request) {
        Filme filme = buscarPorId(id);
        request.aplicarEm(filme);
        return filmeRepository.save(filme);
    }

    /** Filmes com sessões cadastradas não podem ser excluídos (o banco recusa e a API responde 409). */
    @Transactional
    public void excluir(Long id) {
        if (!filmeRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Filme não encontrado.");
        }
        filmeRepository.deleteById(id);
        filmeRepository.flush();
    }
}
